package boneyard.game.stages;

import boneyard.core.content.HouseRule;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreResult;
import boneyard.core.scoring.ScoreStep;
import boneyard.core.scoring.ScoringEngine;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.fx.Popup;
import boneyard.game.fx.ScreenFx;
import boneyard.game.fx.TotalBurst;
import boneyard.game.ui.IconSlot;
import boneyard.game.view.GridView;
import boneyard.game.view.StoneSprite;
import java.util.List;
import org.openpatch.scratch.Color;

/**
 * Plays back a {@link ScoreResult} one {@link ScoreStep} at a time: a popup where it happened, a
 * sound, a glow, and the points and Mult counters ticking up. Then the total slams onto the board
 * and flies into the score, which counts up.
 *
 * <p>This is where the scoring engine's list of steps turns into the feeling of a combo. The
 * engine computed everything in one go; the animation only replays it. Three things make it
 * build up: every step plays the next note of a scale (points on bone, Mult on glass, x Mult on a
 * deep bell), the chips punch with every change, and once the play is big enough to beat the
 * score line on its own, soul fire catches around the chips and burns higher as the play grows.
 */
final class ScoreAnimator {

  private enum Phase { IDLE, STEPS, TOTAL, COUNT, DONE }

  private final TableStage stage;
  private final GridView grid;
  private final ScreenFx fx;
  private Phase phase = Phase.IDLE;
  private List<ScoreStep> steps = List.of();
  private ScoreResult result;
  private Runnable onDone;
  private int index;
  private double timer;
  private double delay;
  private long from;
  private long to;
  private double countT;
  private int ticks;
  /** The notes played so far: every scoring step climbs one higher. */
  private int note;
  private int xmults;
  private int countTicks;
  /** What this play needs to beat the score line on its own. */
  private double need;
  private boolean burning;
  /** How often each charm spoke this play: its popups step downwards instead of piling up. */
  private final java.util.Map<String, Integer> ruleSteps = new java.util.HashMap<>();

  ScoreAnimator(TableStage stage, GridView grid, ScreenFx fx) {
    this.stage = stage;
    this.grid = grid;
    this.fx = fx;
  }

  boolean isRunning() {
    return this.phase != Phase.IDLE;
  }

  void start(ScoreResult result, long scoreBefore, Runnable onDone) {
    this.result = result;
    this.steps = result.steps();
    this.onDone = onDone;
    this.index = 0;
    this.timer = 0.15;
    this.ticks = 0;
    this.note = 0;
    this.xmults = 0;
    this.countTicks = 0;
    this.burning = false;
    this.ruleSteps.clear();
    long target = this.stage.table().target();
    this.need = Math.max(1, scoreBefore < target ? target - scoreBefore : target);
    double speed = Session.settings.animationSpeed;
    // long chains of steps play faster, so a big combo never drags
    this.delay = Math.max(0.09, Math.min(0.34, 4.5 / Math.max(1, this.steps.size()))) / speed;
    this.from = scoreBefore;
    this.to = scoreBefore + result.total();
    this.phase = Phase.STEPS;
    this.stage.showCalc(0, 1);
  }

  void update() {
    if (this.phase == Phase.IDLE) {
      return;
    }
    this.timer -= 1 / 60.0;
    if (this.timer > 0) {
      return;
    }
    switch (this.phase) {
      case STEPS -> {
        if (this.index < this.steps.size()) {
          this.show(this.steps.get(this.index++));
          this.timer = this.delay;
        } else {
          this.phase = Phase.TOTAL;
          this.timer = 0.05;
        }
      }
      case TOTAL -> {
        this.showTotal();
        this.phase = Phase.COUNT;
        this.countT = 0;
        this.timer = 0.35 / Session.settings.animationSpeed;
      }
      case COUNT -> {
        this.countT = Math.min(1, this.countT + 1 / 60.0 / 0.6 * Session.settings.animationSpeed);
        double eased = 1 - Math.pow(1 - this.countT, 3);
        long before = this.stage.shownScore();
        long now = this.from + Math.round((this.to - this.from) * eased);
        this.stage.showScore(now);
        long target = this.stage.table().target();
        if (before < target && now >= target) {
          this.crossed();
        }
        // the counter ticks, higher and higher
        int tickNow = (int) (this.countT * 8);
        if (tickNow > this.countTicks && this.countT < 1) {
          this.countTicks = tickNow;
          this.stage.playSound(Sfx.tick(tickNow), 45);
        }
        if (this.countT >= 1) {
          this.phase = Phase.DONE;
          this.stage.soulFire().setHeat(0);
          this.timer = 0.45 / Session.settings.animationSpeed;
        }
      }
      case DONE -> {
        this.phase = Phase.IDLE;
        if (this.onDone != null) {
          this.onDone.run();
        }
      }
      default -> { }
    }
  }

  /** The score line was crossed: the big moment. */
  private void crossed() {
    this.fx.shockwave(TableStage.GRID_X, TableStage.GRID_Y);
    this.fx.flash(0.8);
    this.fx.shake(14);
    this.fx.sparks(TableStage.LEFT_X, TableStage.SCORE_Y, Style.BRASS_LIGHT, 50);
    this.fx.sparks(TableStage.LEFT_X, TableStage.SCORE_Y, Style.SOULS, 30);
    this.stage.playSound(Sfx.CROSSED, 100);
  }

  /** Soul fire: off below the line, catching at it, higher the more the play beats it by. */
  private void heat(double points, double mult) {
    double ratio = points * mult / this.need;
    if (ratio < 1) {
      this.stage.soulFire().setHeat(0);
      return;
    }
    if (!this.burning) {
      this.burning = true;
      this.stage.playSound(Sfx.FIRE, 90);
      this.fx.shake(4);
    }
    this.stage.soulFire().setHeat(1 + Math.log(ratio) / Math.log(4));
  }

  private void showTotal() {
    double x = TableStage.GRID_X;
    double y = TableStage.GRID_Y;
    boolean huge = this.result.total() >= this.need;
    double hold = 0.25 / Session.settings.animationSpeed;
    this.stage.add(new TotalBurst(Style.number(this.result.total()), huge, x, y, TableStage.LEFT_X, TableStage.SCORE_Y, hold));
    if (huge) {
      this.stage.playSound(Sfx.TOTAL_BIG, 100);
      this.fx.shockwave(x, y);
      this.fx.aberration(1);
      this.fx.flash(0.35);
      this.fx.shake(12);
      this.fx.sparks(x, y, Style.SOULS, 50);
      this.fx.sparks(x, y, Style.BONE, 20);
    } else {
      this.stage.playSound(Sfx.TOTAL, 90);
      if (this.result.total() >= this.need / 3) {
        this.fx.aberration(0.6);
        this.fx.shake(6);
        this.fx.sparks(x, y, Style.BRASS_LIGHT, 24);
      }
    }
  }

  private void show(ScoreStep step) {
    this.stage.showCalc(step.pointsAfter(), step.multAfter());
    this.heat(step.pointsAfter(), step.multAfter());
    this.ticks++;
    String source = step.source();
    double[] at = this.where(step);
    String caption = this.caption(source);
    boolean wake = source.equals(ScoringEngine.WAKE);
    Color captionColor = wake ? Style.SOULS : source.startsWith("pattern.") ? Style.BRASS_LIGHT
        : source.startsWith("boss.") || source.startsWith("disabled.") ? Style.BAD : Style.BONE;

    if (step.points() != 0) {
      this.stage.add(new Popup("+" + Style.number(Math.round(step.points())), "chip_points", caption, captionColor,
          at[0], at[1]));
      this.stage.playSound(Sfx.bone(this.note++), 75);
      if (source.equals("stone")) {
        this.stage.playSound(Sfx.CLACK, 40);
      }
      this.stage.punchCalc(true);
    } else if (step.multAdd() != 0) {
      String sign = step.multAdd() > 0 ? "+" : "";
      this.stage.add(new Popup(sign + Style.mult(step.multAdd()) + " " + I18n.t("mult.short"), "chip_mult",
          source.startsWith("pattern.") ? null : caption, captionColor, at[0], at[1]));
      this.stage.playSound(step.multAdd() > 0 ? Sfx.mult(this.note++) : Sfx.DENY, 75);
      this.stage.punchCalc(false);
    } else if (step.multTimes() != 1) {
      this.stage.add(new Popup(Style.factor(step.multTimes()) + " " + I18n.t("mult.short"), "chip_mult", caption,
          captionColor, at[0], at[1]));
      this.stage.punchCalc(false);
      if (step.multTimes() > 1) {
        // every x Mult of a play hits harder than the one before
        this.stage.playSound(Sfx.xmult(this.xmults), 95);
        this.fx.aberration(0.5 + 0.15 * this.xmults);
        this.fx.shake(5 + 2 * this.xmults);
        this.fx.sparks(at[0], at[1], Style.MULT, 10 + 4 * this.xmults);
        this.xmults++;
        this.note++;
      } else {
        // a broken joint cracks; a curse or a bad die thuds
        this.stage.playSound(source.startsWith("joint.") ? Sfx.WALL : Sfx.DENY, 85);
        if (source.startsWith("joint.")) {
          this.fx.shake(4);
        }
      }
    } else if (step.souls() != 0) {
      this.stage.add(new Popup("+" + step.souls() + " " + I18n.t("souls.short"), "chip_souls", caption, captionColor, at[0], at[1]));
      this.stage.playSound(Sfx.COIN, 80);
    } else {
      // a note: something happened that changes no number
      this.stage.add(new Popup("", null, caption, captionColor, at[0], at[1]));
      this.stage.playSound(source.contains("ROTTEN") ? Sfx.CRUMBLE : Sfx.TICK, 70);
    }

    if (wake) {
      this.stage.playSound(Sfx.FIRE, 70);
      this.fx.sparks(at[0], at[1], Style.SOULS, 12);
    }

    // make the source of the step light up
    if (step.at() != null) {
      this.grid.cellAt(step.at()).pulse();
      PlacedStone placed = this.stage.table().grid().cell(step.at()).occupant();
      if (placed != null) {
        StoneSprite sprite = this.grid.spriteOf(placed);
        if (sprite != null) {
          if (wake) {
            sprite.setSpent(false);
          }
          sprite.glow();
        }
      }
    }
    if (source.startsWith("rule.")) {
      IconSlot slot = this.ruleSlotFor(source.substring(5));
      if (slot != null) {
        slot.wiggle();
      }
    }
  }

  private IconSlot ruleSlotFor(String id) {
    HouseRule relic = this.stage.table().run().relic();
    if (relic != null && relic.id().equals(id)) {
      return this.stage.relicSlot();
    }
    List<HouseRule> rules = this.stage.table().run().rules();
    for (int i = 0; i < rules.size(); i++) {
      if (rules.get(i).id().equals(id)) {
        return this.stage.ruleSlot(i);
      }
    }
    return null;
  }

  /** @return where to show a step: its cell, its rule slot, or the middle of the board */
  private double[] where(ScoreStep step) {
    String source = step.source();
    if (source.startsWith("rule.")) {
      IconSlot slot = this.ruleSlotFor(source.substring(5));
      if (slot != null) {
        // in the free strip left of the charms: above them is the header, beside them the board
        int repeat = this.ruleSteps.merge(source, 1, Integer::sum) - 1;
        return new double[] {TableStage.RIGHT_X - TableStage.COLUMN_W / 2 - 48, slot.getY() - 6 - 22 * (repeat % 4)};
      }
    }
    if (source.startsWith("pattern.") || source.startsWith("disabled.")) {
      return new double[] {TableStage.GRID_X + ((this.ticks % 3) - 1) * 70, TableStage.GRID_Y + 50};
    }
    if (source.startsWith("boss.")) {
      return new double[] {TableStage.LEFT_X, TableStage.BOSS_PORTRAIT_Y};
    }
    Pos p = step.at();
    if (p != null) {
      return new double[] {this.grid.cellX(p.x()), this.grid.cellY(p.y()) + 8};
    }
    return new double[] {TableStage.GRID_X, TableStage.GRID_Y};
  }

  /** @return a short caption for a step, e.g. "Fives!" or the rule's name */
  private String caption(String source) {
    if (source.startsWith("pattern.")) {
      return Names.pattern(Pattern.valueOf(source.substring(8))) + "!";
    }
    if (source.startsWith("disabled.")) {
      return I18n.t("step.disabled", Names.pattern(Pattern.valueOf(source.substring(9))));
    }
    if (source.startsWith("rule.")) {
      return I18n.t("rule." + source.substring(5) + ".name");
    }
    if (source.startsWith("boss.")) {
      return I18n.t(source + ".name");
    }
    if (source.equals("stone")) {
      return null;
    }
    return I18n.has("step." + source) ? I18n.t("step." + source) : null;
  }
}
