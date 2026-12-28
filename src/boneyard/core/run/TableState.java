package boneyard.core.run;

import boneyard.core.content.Boss;
import boneyard.core.content.Effect;
import boneyard.core.content.ToolType;
import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Grid;
import boneyard.core.model.Inlay;
import boneyard.core.model.OpenEnd;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.model.Restriction;
import boneyard.core.model.Stone;
import boneyard.core.rules.JoinRules;
import boneyard.core.rules.LegalMoves;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreResult;
import boneyard.core.scoring.ScoringEngine;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * One table (one round): the grid, the hand, the boneyard and the score.
 *
 * <p>A play works in two phases. First the player <em>stages</em> up to three stones with
 * {@link #stage(Placement)}; they lie on the grid and can be taken back with {@link #unstage()}.
 * Then {@link #play()} scores them all at once and refills the hand.
 */
public final class TableState {

  /** At most this many stones can be knocked away at once. */
  public static final int MAX_KNOCK = 3;

  private final RunState run;
  private final TableOffer offer;
  private final Grid grid;
  private final Random random;
  private final Random drawRandom;
  private final Deque<Stone> drawPile = new ArrayDeque<>();
  private final List<Stone> hand = new ArrayList<>();
  private final List<Effect> effects = new ArrayList<>();
  private JoinRules joinRules;
  private int handSize;
  private final int maxPerPlay;
  private int playsLeft;
  private int knocksLeft;
  private int playNumber = 1;
  private long score;
  /** A boss table's half: 2 once its score line was reached the first time (see {@link Boss}). */
  private int phase = 1;
  private int soulsEarned;
  private final List<PlacedStone> pending = new ArrayList<>();
  private List<PlacedStone> lastPlay = List.of();
  private Set<Pattern> lastTriggered = EnumSet.noneOf(Pattern.class);
  private final Set<Stone> destroyed = Collections.newSetFromMap(new java.util.IdentityHashMap<>());

  TableState(RunState run, TableOffer offer) {
    this.run = run;
    this.offer = offer;
    // two streams: the draw pile, and the luck of scoring and effects (dice, wishbone, rot, bosses),
    // so how a plot is played does not change which stones come next
    this.random = run.stream("luck", run.hall(), offer.kind().ordinal());
    this.drawRandom = run.stream("draw", run.hall(), offer.kind().ordinal());
    this.grid = Grid.fromTemplate(offer.layout());
    this.effects.addAll(run.rules());
    if (run.relic() != null) {
      this.effects.add(run.relic());
    }
    if (offer.boss() != null) {
      this.effects.add(offer.boss());
    }
    this.effects.add(offer.modifier());
    this.effects.add(run.stake());

    JoinRules rules = JoinRules.CLASSIC;
    int hand = RunState.BASE_HAND + run.handBonus();
    int plays = RunState.BASE_PLAYS + run.playsBonus();
    int knocks = RunState.BASE_KNOCKS + run.knocksBonus();
    int perPlay = RunState.BASE_STONES_PER_PLAY;
    for (Effect e : this.effects) {
      rules = e.joinRules(rules);
      hand += e.handSizeDelta();
      plays += e.playsDelta();
      knocks += e.knocksDelta();
      perPlay += e.stonesPerPlayDelta();
    }
    if (offer.kind() == TableKind.BOSS) {
      plays += run.stake().bossPlaysDelta();
    }
    this.joinRules = rules;
    this.handSize = Math.max(3, hand);
    this.playsLeft = Math.max(1, plays);
    this.knocksLeft = Math.max(0, knocks);
    this.maxPerPlay = Math.max(1, perPlay);

    // the run's own cells first, so that bosses can change them
    for (CellType upgrade : run.cellUpgrades()) {
      this.scatter(upgrade, 1);
    }
    for (Effect e : this.effects) {
      e.onTableStart(this);
    }
    if (offer.boss() != null) {
      offer.boss().beginFight(this);
    }
    List<Stone> shuffled = new ArrayList<>(run.bag());
    Collections.shuffle(shuffled, this.drawRandom);
    this.drawPile.addAll(shuffled);
    this.draw(this.handSize);
  }

  // ---- reading the state ------------------------------------------------------------------

  public RunState run() {
    return this.run;
  }

  public TableOffer offer() {
    return this.offer;
  }

  public Boss boss() {
    return this.offer.boss();
  }

  public Grid grid() {
    return this.grid;
  }

  public Random random() {
    return this.random;
  }

  public List<Stone> hand() {
    return Collections.unmodifiableList(this.hand);
  }

  public Deque<Stone> drawPile() {
    return this.drawPile;
  }

  /** @return house rules (left to right), the relic, the boss, the table modifier, then the depth */
  public List<Effect> effects() {
    return Collections.unmodifiableList(this.effects);
  }

  public JoinRules joinRules() {
    return this.joinRules;
  }

  public int handSize() {
    return this.handSize;
  }

  public int maxPerPlay() {
    return this.maxPerPlay;
  }

  public int playsLeft() {
    return this.playsLeft;
  }

  public int knocksLeft() {
    return this.knocksLeft;
  }

  /** @return the number of the play being made now: 1 for the first */
  public int playNumber() {
    return this.playNumber;
  }

  public boolean isLastPlay() {
    return this.playsLeft == 1;
  }

  public long score() {
    return this.score;
  }

  /** @return the score line; a boss table has it twice (see {@link #phase()}) */
  public long target() {
    return this.offer.target();
  }

  /** @return 1, or 2 on a boss table once its score line was reached the first time */
  public int phase() {
    return this.phase;
  }

  public int soulsEarned() {
    return this.soulsEarned;
  }

  public List<PlacedStone> pending() {
    return Collections.unmodifiableList(this.pending);
  }

  public List<PlacedStone> lastPlay() {
    return this.lastPlay;
  }

  public Set<Pattern> lastTriggered() {
    return this.lastTriggered;
  }

  public boolean isWon() {
    return this.score >= this.target();
  }

  public boolean isOver() {
    return this.isWon() || this.playsLeft <= 0;
  }

  /** An iron stone ignores negative cells. */
  public boolean isNegativeIgnored(PlacedStone stone) {
    return stone.stone().inlay() == Inlay.IRON;
  }

  public Set<Stone> destroyed() {
    return Collections.unmodifiableSet(this.destroyed);
  }

  // ---- moves ------------------------------------------------------------------------------

  public List<Placement> legalMoves(Stone stone) {
    return LegalMoves.forStone(this.grid, stone, this.joinRules);
  }

  /** @return whether no stone in the hand can be placed anywhere */
  public boolean isBlocked() {
    if (this.grid.isEmpty() && !this.hand.isEmpty()) {
      return false;
    }
    for (Stone s : this.hand) {
      if (!this.legalMoves(s).isEmpty()) {
        return false;
      }
    }
    return true;
  }

  public boolean canStage() {
    return !this.isOver() && this.pending.size() < this.maxPerPlay;
  }

  /** Puts a stone from the hand on the grid, for the play being prepared. */
  public PlacedStone stage(Placement placement) {
    if (!this.canStage()) {
      throw new IllegalStateException("No more stones this play");
    }
    if (!this.hand.remove(placement.stone())) {
      throw new IllegalArgumentException(placement.stone() + " is not in the hand");
    }
    PlacedStone placed = this.grid.place(placement, this.playNumber);
    this.pending.add(placed);
    return placed;
  }

  /** Takes the last staged stone back into the hand. */
  public PlacedStone unstage() {
    if (this.pending.isEmpty()) {
      return null;
    }
    PlacedStone last = this.pending.remove(this.pending.size() - 1);
    this.grid.undo();
    this.hand.add(last.stone());
    return last;
  }

  /**
   * Takes a staged stone of this play back into the hand, to put it somewhere else. The stones
   * staged after it are lifted too and laid again in order where they still fit; one that hung on
   * the lifted stone (or on another that no longer fits) goes back into the hand as well.
   *
   * @return the stones now back in the hand, the lifted one first; empty if it was not staged
   */
  public List<Stone> pickUp(PlacedStone target) {
    int index = this.pending.indexOf(target);
    if (index < 0) {
      return List.of();
    }
    List<PlacedStone> later = new ArrayList<>(this.pending.subList(index + 1, this.pending.size()));
    while (this.pending.size() > index) {
      this.unstage();
    }
    List<Stone> back = new ArrayList<>(List.of(target.stone()));
    for (PlacedStone old : later) {
      Placement previous = old.placement();
      Placement again = this.legalMoves(old.stone()).stream()
          .filter(p -> p.first().equals(old.first()) && p.second().equals(old.second())
              && p.firstIsTop() == previous.firstIsTop()
              && sameEnd(p.end(), previous.end()) && p.join().isBroken() == previous.join().isBroken())
          .findFirst().orElse(null);
      if (again != null) {
        this.stage(again);
      } else {
        back.add(old.stone());
      }
    }
    return back;
  }

  private static boolean sameEnd(OpenEnd a, OpenEnd b) {
    return a == null ? b == null : b != null && a.pos().equals(b.pos()) && a.owner().stone() == b.owner().stone();
  }

  /** For tests and the debug key: the score jumps to the score line, so the table is won. */
  public void debugWin() {
    this.score = Math.max(this.score, this.target());
  }

  /** Scores the staged stones, refills the hand and moves on to the next play. */
  public ScoreResult play() {
    if (this.pending.isEmpty() || this.isOver()) {
      throw new IllegalStateException("Nothing to play");
    }
    ScoreResult result = ScoringEngine.score(this, this.pending);
    // saturating: deep in endless mode a score must never wrap around to negative
    this.score = this.score > Long.MAX_VALUE - result.total() ? Long.MAX_VALUE : this.score + result.total();
    this.soulsEarned += result.souls();
    this.run.addSouls(result.souls());
    this.run.stats().recordPlay(result.total(), this.pending.size());
    this.lastTriggered = result.triggered();
    this.lastPlay = List.copyOf(this.pending);
    if (this.boss() != null) {
      boolean beaten = this.boss().breakSeals(this.pending);
      if (beaten) {
        this.liftBoss();
      }
      this.rewardSeals(beaten);
    }
    // after the seals: a stone on an old seal still breaks it
    if (this.boss() != null && this.phase < this.boss().lines() && this.score >= this.target()) {
      // the boss's first line: the score starts again from nothing, the boss rages
      this.phase++;
      this.score = 0;
      // a fresh start: the second half never begins with no play left
      this.playsLeft += Boss.SECOND_HALF_PLAYS;
      this.boss().enterSecondPhase(this);
    }
    this.pending.clear();
    this.grid.commit();
    this.endPlay();
    return result;
  }

  /** @return what the staged stones would score if played now */
  public ScoreResult preview() {
    return ScoringEngine.preview(this, this.pending);
  }

  /** No stone fits: give up this play and draw an extra stone. */
  public void pass() {
    while (!this.pending.isEmpty()) {
      this.unstage();
    }
    this.lastTriggered = EnumSet.noneOf(Pattern.class);
    this.lastPlay = List.of();
    if (this.boss() != null) {
      this.boss().clearTurn();
    }
    if (!this.drawPile.isEmpty()) {
      this.hand.add(this.drawPile.poll());
    }
    this.endPlay();
  }

  private void endPlay() {
    this.playsLeft--;
    this.playNumber++;
    this.draw(this.handSize - this.hand.size());
    for (Effect e : this.effects) {
      e.afterPlay(this);
    }
    if (this.boss() != null) {
      this.boss().endTurn(this);
    }
  }

  /**
   * Broken seals pay: a soul each, and breaking every seal raises the relic a tier (souls instead
   * when there is no relic or it is at the top tier).
   */
  private void rewardSeals(boolean beaten) {
    int souls = this.boss().lastTurn().brokenSeals().size() * Boss.SEAL_SOULS;
    boolean relicUp = false;
    if (beaten) {
      boneyard.core.content.HouseRule relic = this.run.relic();
      if (relic != null && relic.tier() < boneyard.core.content.HouseRule.MAX_TIER) {
        relic.raiseTier();
        relicUp = true;
      } else {
        souls += Boss.BEATEN_SOULS;
      }
    }
    if (souls > 0) {
      this.run.addSouls(souls);
      this.soulsEarned += souls;
    }
    this.boss().rewarded(souls, relicUp);
  }

  /**
   * Every seal is broken: the boss's rule is lifted. It leaves the effects (no more scoring twists
   * or moves), the joints are the table's own again, and a hand it shrank grows back.
   */
  private void liftBoss() {
    Boss boss = this.boss();
    if (!this.effects.remove(boss)) {
      return;
    }
    JoinRules rules = JoinRules.CLASSIC;
    for (Effect e : this.effects) {
      rules = e.joinRules(rules);
    }
    this.joinRules = rules;
    this.handSize = Math.max(3, this.handSize - boss.handSizeDelta());
  }

  public boolean canKnock() {
    return this.knocksLeft > 0 && !this.hand.isEmpty() && !this.isOver();
  }

  /** Replaces up to three stones from the hand, leaving staged stones on the grid. */
  public void knock(List<Stone> stones) {
    if (!this.canKnock() || stones.isEmpty() || stones.size() > MAX_KNOCK) {
      throw new IllegalStateException("Cannot knock now");
    }
    List<Stone> knocked = List.copyOf(stones);
    if (!this.hand.containsAll(knocked) || new LinkedHashSet<>(knocked).size() != knocked.size()) {
      throw new IllegalArgumentException("Only distinct stones from the hand can be buried");
    }
    this.hand.removeAll(knocked);
    this.knocksLeft--;
    this.draw(knocked.size());
    for (Effect e : this.effects) {
      e.onKnock(this, knocked);
    }
  }

  /**
   * For the tutorial: a stone from an earlier play already on the board, and a fixed hand; the rest
   * of the bag stays the draw pile.
   *
   * @param start the stone on the board: its two numbers and two cells, {a, b, x1, y1, x2, y2}
   * @param hand the stones in hand, as {a, b} pairs
   */
  void rig(int[] start, int[][] hand) {
    this.drawPile.addAll(this.hand);
    this.hand.clear();
    Stone first = this.takeFromPile(start[0], start[1]);
    Pos a = new Pos(start[2], start[3]);
    Pos b = new Pos(start[4], start[5]);
    Placement placement = this.legalMoves(first).stream()
        .filter(p -> p.first().equals(a) && p.second().equals(b) && p.firstValue() == start[0])
        .findFirst().orElseThrow();
    this.grid.place(placement, 0);
    for (int[] pair : hand) {
      this.hand.add(this.takeFromPile(pair[0], pair[1]));
    }
  }

  private Stone takeFromPile(int x, int y) {
    Stone stone = this.drawPile.stream()
        .filter(s -> (s.top() == x && s.bottom() == y) || (s.top() == y && s.bottom() == x))
        .findFirst().orElseThrow(() -> new IllegalStateException("no " + x + "|" + y + " in the pile"));
    this.drawPile.remove(stone);
    return stone;
  }

  private void draw(int count) {
    for (int i = 0; i < count && !this.drawPile.isEmpty(); i++) {
      this.hand.add(this.drawPile.poll());
    }
  }

  /** Sorts the hand by pips, high first, so similar stones sit together. */
  public void sortHand() {
    this.hand.sort((a, b) -> Integer.compare(b.pips() * 10 + Math.max(b.top(), b.bottom()),
        a.pips() * 10 + Math.max(a.top(), a.bottom())));
  }

  // ---- tools ------------------------------------------------------------------------------

  /**
   * Uses a tool from the run's tool slots.
   *
   * @param tool the tool
   * @param target the selected stone in the hand, for tools that need one
   * @return whether the tool was used (and is gone)
   */
  public boolean useTool(ToolType tool, Stone target) {
    if (!this.run.tools().contains(tool) || this.isOver()) {
      return false;
    }
    if (tool.needsStone && (target == null || !this.hand.contains(target))) {
      return false;
    }
    switch (tool) {
      case CHISEL -> target.setPips(target.top() + 1, target.bottom() + 1);
      case NEEDLE -> target.addGhostPip();
      case SAW -> {
        this.hand.remove(target);
        this.run.removeStone(target);
        this.draw(1);
      }
      case CHALK -> this.run.levels().levelUp(
          this.lastTriggered.isEmpty() ? Pattern.FIVES : this.lastTriggered.iterator().next(), 1);
      case PAINT -> this.scatter(CellType.BONUS, 3);
      case SCRUB -> {
        for (Pos p : this.grid.positions()) {
          Cell cell = this.grid.cell(p);
          if (cell.type().isNegative() && cell.type() != CellType.WALL) {
            cell.setType(CellType.NORMAL);
          }
          cell.setRestriction(Restriction.NONE);
        }
      }
      case GILD -> target.setInlay(Inlay.GOLD);
      case MOULD -> target.setInlay(Inlay.ROTTEN);
      case SHUFFLE -> {
        List<Stone> back = new ArrayList<>(this.hand);
        this.hand.clear();
        Collections.shuffle(back, this.drawRandom);
        List<Stone> pile = new ArrayList<>(this.drawPile);
        pile.addAll(back);
        Collections.shuffle(pile, this.drawRandom);
        this.drawPile.clear();
        this.drawPile.addAll(pile);
        this.draw(this.handSize);
      }
    }
    this.run.removeTool(tool);
    return true;
  }

  // ---- helpers for effects ----------------------------------------------------------------

  /** Turns {@code count} random free, normal, unrestricted cells into the given type. */
  public void scatter(CellType type, int count) {
    List<Pos> candidates = new ArrayList<>();
    for (Pos p : this.grid.positions()) {
      Cell c = this.grid.cell(p);
      if (c.type() == CellType.NORMAL && c.isFree() && c.restriction() == Restriction.NONE && !c.isFogged()) {
        candidates.add(p);
      }
    }
    Collections.shuffle(candidates, this.random);
    for (int i = 0; i < count && i < candidates.size(); i++) {
      this.grid.cell(candidates.get(i)).setType(type);
    }
  }

  /**
   * Lays a stone from no bag in the middle of the empty grid, as if from an earlier game: the
   * first stone of the plot must join it. Used by the "old grave" plot.
   */
  public void layOldStone(Stone stone) {
    List<Placement> moves = this.legalMoves(stone);
    Placement best = null;
    double bestDistance = Double.MAX_VALUE;
    double cx = (this.grid.width() - 1) / 2.0;
    double cy = (this.grid.height() - 1) / 2.0;
    for (Placement p : moves) {
      Cell a = this.grid.cell(p.first());
      Cell b = this.grid.cell(p.second());
      if (a.type() != CellType.NORMAL || b.type() != CellType.NORMAL || p.first().y() != p.second().y()) {
        continue;
      }
      double d = Math.abs((p.first().x() + p.second().x()) / 2.0 - cx) + Math.abs(p.first().y() - cy);
      if (d < bestDistance) {
        bestDistance = d;
        best = p;
      }
    }
    if (best != null) {
      this.grid.place(best, 0);
      this.grid.commit();
    }
  }

  /** Marks a stone to leave the bag when the table ends (cracked cells, rotten stones that crumbled). */
  public void destroyAfterTable(Stone stone) {
    this.destroyed.add(stone);
  }

  // ---- the save format ----------------------------------------------------------------------

  /**
   * The table in a save file. Public fields: the save format writes them as JSON. The pending and
   * last stones are indices into the grid's placed stones; the effects are rebuilt from the run
   * (rules, relic, boss unless lifted, modifier, depth), as the table started with them.
   */
  public static final class Saved {
    public TableOffer.Saved offer;
    public Grid.Saved grid;
    public long random;
    public long drawRandom;
    public List<Stone.Saved> drawPile = new ArrayList<>();
    public List<Stone.Saved> hand = new ArrayList<>();
    /** Whether the boss's rule was lifted (every seal broken): it is not in the effects. */
    public boolean bossLifted;
    public JoinRules.Saved joinRules;
    public int handSize;
    public int maxPerPlay;
    public int playsLeft;
    public int knocksLeft;
    public int playNumber;
    public long score;
    public int phase = 1;
    public int soulsEarned;
    public List<Integer> pending = new ArrayList<>();
    public List<Integer> lastPlay = new ArrayList<>();
    public Set<Pattern> lastTriggered = EnumSet.noneOf(Pattern.class);
    public List<Stone.Saved> destroyed = new ArrayList<>();
  }

  /**
   * @return this table as save data. Both streams are re-seeded to their saved seeds, so the table
   *     goes on from exactly where a restored table would.
   */
  public Saved save() {
    Saved saved = new Saved();
    saved.offer = this.offer.save(this.run.bosses());
    saved.grid = this.grid.save();
    saved.random = this.random.nextLong();
    this.random.setSeed(saved.random);
    saved.drawRandom = this.drawRandom.nextLong();
    this.drawRandom.setSeed(saved.drawRandom);
    for (Stone stone : this.drawPile) {
      saved.drawPile.add(stone.save());
    }
    for (Stone stone : this.hand) {
      saved.hand.add(stone.save());
    }
    saved.bossLifted = this.offer.boss() != null && !this.effects.contains(this.offer.boss());
    saved.joinRules = this.joinRules.save();
    saved.handSize = this.handSize;
    saved.maxPerPlay = this.maxPerPlay;
    saved.playsLeft = this.playsLeft;
    saved.knocksLeft = this.knocksLeft;
    saved.playNumber = this.playNumber;
    saved.score = this.score;
    saved.phase = this.phase;
    saved.soulsEarned = this.soulsEarned;
    for (PlacedStone stone : this.pending) {
      saved.pending.add(this.grid.placed().indexOf(stone));
    }
    for (PlacedStone stone : this.lastPlay) {
      saved.lastPlay.add(this.grid.placed().indexOf(stone));
    }
    saved.lastTriggered = Set.copyOf(this.lastTriggered);
    for (Stone stone : this.destroyed) {
      saved.destroyed.add(stone.save());
    }
    return saved;
  }

  /** Rebuilds a table from its save data; nothing is set up anew, every field is as it was saved. */
  public static TableState restore(Saved saved, RunState run, Restore restore) {
    return new TableState(saved, run, restore);
  }

  private TableState(Saved saved, RunState run, Restore restore) {
    this.run = run;
    this.offer = TableOffer.restore(saved.offer, run.bosses());
    this.grid = Grid.restore(saved.grid, restore.stones());
    this.random = new Random(saved.random);
    this.drawRandom = new Random(saved.drawRandom);
    for (Stone.Saved stone : saved.drawPile) {
      this.drawPile.add(restore.stone(stone));
    }
    for (Stone.Saved stone : saved.hand) {
      this.hand.add(restore.stone(stone));
    }
    // the effects the table started with, in order, minus a boss whose rule was lifted
    this.effects.addAll(run.rules());
    if (run.relic() != null) {
      this.effects.add(run.relic());
    }
    if (this.offer.boss() != null && !saved.bossLifted) {
      this.effects.add(this.offer.boss());
    }
    this.effects.add(this.offer.modifier());
    this.effects.add(run.stake());
    this.joinRules = JoinRules.restore(saved.joinRules);
    this.handSize = saved.handSize;
    this.maxPerPlay = saved.maxPerPlay;
    this.playsLeft = saved.playsLeft;
    this.knocksLeft = saved.knocksLeft;
    this.playNumber = saved.playNumber;
    this.score = saved.score;
    this.phase = saved.phase;
    this.soulsEarned = saved.soulsEarned;
    for (int index : saved.pending) {
      this.pending.add(this.grid.placed().get(index));
    }
    this.lastPlay = saved.lastPlay.stream().map(index -> this.grid.placed().get(index)).toList();
    this.lastTriggered.addAll(saved.lastTriggered);
    for (Stone.Saved stone : saved.destroyed) {
      this.destroyed.add(restore.stone(stone));
    }
  }
}
