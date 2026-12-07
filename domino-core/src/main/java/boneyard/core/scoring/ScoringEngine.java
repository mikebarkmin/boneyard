package boneyard.core.scoring;

import boneyard.core.content.Effect;
import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Inlay;
import boneyard.core.model.Placement;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.core.run.TableState;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Scores one play. The order is fixed and visible to the player:
 *
 * <ol>
 *   <li>effects prepare (e.g. a boss disables a pattern),
 *   <li>patterns on the open ends,
 *   <li>every placed stone: pips, the cells under it, its inlay,
 *   <li>house rules from left to right, then the boss and the table modifier,
 *   <li>every broken joint (numbers that do not match) halves the Mult,
 *   <li>score = points x Mult.
 * </ol>
 *
 * <p>The engine only computes. It returns a {@link ScoreResult} with every {@link ScoreStep}, and
 * the game animates them. This split between logic and presentation is the main idea of the
 * code base.
 */
public final class ScoringEngine {

  public static final String WAKE = "inlay.WAKE";

  /** Dice cells roll one of these Mult factors. */
  private static final double[] DICE = {0.5, 1, 1.5, 2, 3};

  private ScoringEngine() {}

  /** Scores a play for real. */
  public static ScoreResult score(TableState table, List<PlacedStone> play) {
    return score(table, play, false);
  }

  /** Computes what a play would score, without changing anything. */
  public static ScoreResult preview(TableState table, List<PlacedStone> play) {
    return score(table, play, true);
  }

  private static ScoreResult score(TableState table, List<PlacedStone> play, boolean preview) {
    ScoreContext ctx = prepare(table, play, preview);
    scorePatterns(ctx);
    Set<PlacedStone> woken = new HashSet<>();
    for (PlacedStone stone : play) {
      boolean echo = isOn(ctx, stone, CellType.ECHO);
      scoreStone(ctx, stone);
      if (echo) {
        ctx.note("cell.ECHO", stone.first());
        scoreStone(ctx, stone);
      }
      PlacedStone target = wakeTarget(stone.placement(), table.playNumber());
      if (target != null && woken.add(target)) {
        scoreWake(ctx, target);
      }
    }
    for (Effect e : table.effects()) {
      e.onScore(ctx);
    }
    // mistakes last: a broken joint halves everything the play built up
    for (PlacedStone stone : play) {
      if (stone.placement().join().isBroken()) {
        ctx.timesMult("joint.BROKEN", 0.5, stone.first());
      }
    }
    long total = Math.round(ctx.points() * ctx.mult());
    return new ScoreResult(total, ctx.points(), ctx.mult(), ctx.souls(),
        ctx.triggered().isEmpty() ? EnumSet.noneOf(Pattern.class) : EnumSet.copyOf(ctx.triggered()), ctx.steps());
  }

  /** The stone that would wake and its base points before its inlay resolves. */
  public record WakePreview(PlacedStone target, int points) {}

  /** Previews the Wake bonus at a legal drop location without staging the stone. */
  public static WakePreview previewWake(TableState table, Placement placement) {
    int play = table.playNumber();
    PlacedStone target = wakeTarget(placement, play);
    if (target == null || table.pending().stream()
        .anyMatch(stone -> wakeTarget(stone.placement(), play) == target)) {
      return null;
    }
    ScoreContext ctx = prepare(table, table.pending(), true);
    Pos joined = placement.end().pos();
    Pos other = target.first().equals(joined) ? target.second() : target.first();
    return new WakePreview(target, wakePoints(ctx, target, placement.endValue(), target.valueAt(other)));
  }

  private static ScoreContext prepare(TableState table, List<PlacedStone> play, boolean preview) {
    ScoreContext ctx = new ScoreContext(table, play, preview);
    for (Effect e : table.effects()) {
      e.beforeScoring(ctx);
    }
    return ctx;
  }

  private static PlacedStone wakeTarget(Placement placement, int play) {
    if (placement.stone().inlay() != Inlay.WAKE || placement.end() == null || placement.join().isBroken()) {
      return null;
    }
    PlacedStone target = placement.end().owner();
    return target.play() < play ? target : null;
  }

  private static void scoreWake(ScoreContext ctx, PlacedStone target) {
    int points = wakePoints(ctx, target, target.valueAt(target.first()), target.valueAt(target.second()));
    if (points == 0) {
      ctx.note(WAKE, target.first());
    } else {
      ctx.addPoints(WAKE, points, target.first());
    }
    scoreInlay(ctx, target);
  }

  private static int wakePoints(ScoreContext ctx, PlacedStone target, int first, int second) {
    int pips = ctx.isDoublesScoreZero() && first == second ? 0 : first + second;
    return pips + target.stone().bonus();
  }

  private static boolean isOn(ScoreContext ctx, PlacedStone stone, CellType type) {
    return ctx.grid().cell(stone.first()).type() == type || ctx.grid().cell(stone.second()).type() == type;
  }

  private static void scorePatterns(ScoreContext ctx) {
    TableState table = ctx.table();
    boolean handEmpty = table.hand().isEmpty() && table.drawPile().isEmpty();
    List<Pattern> found = PatternDetector.detect(ctx.grid(), ctx.stones(), ctx.isFivesOnThrees(), handEmpty);
    int endSum = ctx.grid().endSum();
    Pos anchor = ctx.stones().isEmpty() ? null : ctx.stones().get(ctx.stones().size() - 1).second();
    for (Pattern p : found) {
      if (ctx.isDisabled(p)) {
        ctx.note("disabled." + p.name(), anchor);
        continue;
      }
      int level = table.run().levels().get(p);
      int times = ctx.repeats(p) * (p == Pattern.MATADOR ? PatternDetector.sevenJoints(ctx.stones()) : 1);
      for (int i = 0; i < times; i++) {
        ctx.addPoints("pattern." + p.name(), p.points(level, endSum), anchor);
        ctx.addMult("pattern." + p.name(), p.mult(level), anchor);
      }
      ctx.triggered().add(p);
    }
  }

  private static void scoreStone(ScoreContext ctx, PlacedStone placed) {
    TableState table = ctx.table();
    Stone stone = placed.stone();
    boolean iron = table.isNegativeIgnored(placed);
    // 1. pips (a double-pip cell doubles its half)
    int pips = 0;
    for (Pos pos : List.of(placed.first(), placed.second())) {
      int value = placed.valueAt(pos);
      if (ctx.isDoublesScoreZero() && placed.isDouble()) {
        value = 0;
      }
      if (ctx.grid().cell(pos).type() == CellType.DOUBLE_PIP) {
        value *= 2;
      }
      pips += value;
    }
    ctx.addPoints("stone", pips + stone.bonus(), placed.first());
    // 2. the cells under it
    for (Pos pos : List.of(placed.first(), placed.second())) {
      Cell cell = ctx.grid().cell(pos);
      if (iron && cell.type().isNegative()) {
        continue;
      }
      switch (cell.type()) {
        case BONUS -> ctx.addMult("cell.BONUS", 3, pos);
        case GOLD -> ctx.addSouls("cell.GOLD", 3, pos);
        case CURSE -> ctx.timesMult("cell.CURSE", 0.5, pos);
        case MINUS -> ctx.addMult("cell.MINUS", -2, pos);
        case DICE -> ctx.timesMult("cell.DICE", DICE[ctx.random().nextInt(DICE.length)], pos);
        case CRACKED -> {
          ctx.destroyAfterTable(stone);
          ctx.note("cell.CRACKED", pos);
        }
        default -> { }
      }
    }
    scoreInlay(ctx, placed);
  }

  private static void scoreInlay(ScoreContext ctx, PlacedStone placed) {
    Stone stone = placed.stone();
    Pos at = placed.first();
    switch (stone.inlay()) {
      case GOLD -> ctx.addSouls("inlay.GOLD", 2, at);
      case ROTTEN -> {
        ctx.timesMult("inlay.ROTTEN", 2, at);
        if (ctx.random().nextInt(4) == 0) {
          ctx.destroyAfterTable(stone);
          ctx.note("inlay.ROTTEN.crumble", at);
        }
      }
      case EMBER -> ctx.addPoints("inlay.EMBER", 5 * ctx.grid().occupiedNeighbours(placed), at);
      case LUCKY -> {
        if (ctx.random().nextInt(3) == 0) {
          ctx.addMult("inlay.LUCKY", 8, at);
        }
      }
      default -> { }
    }
  }
}
