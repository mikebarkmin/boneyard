package boneyard.core.scoring;

import boneyard.core.model.Grid;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The running calculation of one play. Effects (house rules, bosses, cells, inlays) read the
 * board through it and change points and Mult with {@link #addPoints}, {@link #addMult} and
 * {@link #timesMult}; every change is recorded as a {@link ScoreStep}.
 */
public final class ScoreContext {

  private final TableState table;
  private final List<PlacedStone> stones;
  private final List<ScoreStep> steps = new ArrayList<>();
  private final Set<Pattern> triggered = EnumSet.noneOf(Pattern.class);
  private final Set<Pattern> disabled = EnumSet.noneOf(Pattern.class);
  private final Map<Pattern, Integer> repeats = new EnumMap<>(Pattern.class);
  private double points;
  private double mult = 1;
  private int souls;
  private boolean fivesOnThrees;
  private boolean doublesScoreZero;
  private final boolean preview;
  private final Random random;

  public ScoreContext(TableState table, List<PlacedStone> stones, boolean preview) {
    this.table = table;
    this.stones = List.copyOf(stones);
    this.preview = preview;
    // a preview must not change anything, not even the table's random numbers
    this.random = preview ? new Random(42) : table.random();
  }

  /**
   * A preview shows the player what the staged stones would score. Effects that change the
   * board or the bag must check this and do nothing in a preview.
   */
  public boolean isPreview() {
    return this.preview;
  }

  /** Marks a stone to leave the bag after the table (ignored in a preview). */
  public void destroyAfterTable(boneyard.core.model.Stone stone) {
    if (!this.preview) {
      this.table.destroyAfterTable(stone);
    }
  }

  public TableState table() {
    return this.table;
  }

  public Grid grid() {
    return this.table.grid();
  }

  public Random random() {
    return this.random;
  }

  /** @return the stones placed in this play, in placement order */
  public List<PlacedStone> stones() {
    return this.stones;
  }

  public double points() {
    return this.points;
  }

  public double mult() {
    return this.mult;
  }

  public int souls() {
    return this.souls;
  }

  public List<ScoreStep> steps() {
    return Collections.unmodifiableList(this.steps);
  }

  public Set<Pattern> triggered() {
    return this.triggered;
  }

  public void addPoints(String source, double amount, Pos at) {
    if (amount == 0) {
      return;
    }
    this.points = Math.max(0, this.points + amount);
    this.record(source, amount, 0, 1, 0, at);
  }

  public void addMult(String source, double amount, Pos at) {
    if (amount == 0) {
      return;
    }
    this.mult = Math.max(1, this.mult + amount);
    this.record(source, 0, amount, 1, 0, at);
  }

  public void timesMult(String source, double factor, Pos at) {
    if (factor == 1) {
      return;
    }
    this.mult = this.mult * factor;
    this.record(source, 0, 0, factor, 0, at);
  }

  public void addSouls(String source, int amount, Pos at) {
    if (amount == 0) {
      return;
    }
    this.souls += amount;
    this.record(source, 0, 0, 1, amount, at);
  }

  /** A step that changes nothing but tells the player something (e.g. "Crumbled to dust"). */
  public void note(String source, Pos at) {
    this.record(source, 0, 0, 1, 0, at);
  }

  private void record(String source, double p, double mAdd, double mTimes, int amount, Pos at) {
    this.steps.add(new ScoreStep(source, p, mAdd, mTimes, amount, at, this.points, this.mult));
  }

  // ---- switches for effects that run before the patterns -------------------------------------

  /** Stops a pattern from scoring this play. */
  public void disable(Pattern pattern) {
    this.disabled.add(pattern);
  }

  public boolean isDisabled(Pattern pattern) {
    return this.disabled.contains(pattern);
  }

  /** Lets a pattern score more than once. */
  public void repeat(Pattern pattern, int times) {
    this.repeats.put(pattern, times);
  }

  public int repeats(Pattern pattern) {
    return this.repeats.getOrDefault(pattern, 1);
  }

  /** The "All Threes" rule: Fives also triggers on multiples of 3. */
  public void setFivesOnThrees(boolean value) {
    this.fivesOnThrees = value;
  }

  public boolean isFivesOnThrees() {
    return this.fivesOnThrees;
  }

  /** The Purist boss: doubles give no pip points. */
  public void setDoublesScoreZero(boolean value) {
    this.doublesScoreZero = value;
  }

  public boolean isDoublesScoreZero() {
    return this.doublesScoreZero;
  }
}
