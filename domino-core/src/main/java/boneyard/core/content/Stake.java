package boneyard.core.content;

import boneyard.core.model.CellType;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableState;

/**
 * How deep the grave is dug: the difficulty of a run, like a stake in other roguelikes. Every
 * depth keeps the burdens of the depths above it and adds one. Winning a run with a bag opens the
 * next depth for that bag (the game's profile keeps track), so every bag has its own ladder.
 *
 * <p>A depth changes the run in two ways: numbers the run asks for (score lines, souls, prices,
 * charm slots), and an {@link Effect} on every plot (curse cells, fewer burials, fewer plays).
 */
public enum Stake implements Effect {
  /** Depth 0: the game as it is. */
  SURFACE,
  /** Score lines +15 %. */
  DAMP_SOIL,
  /** Start with no souls, every plot pays one soul less. */
  THIN_PURSE,
  /** Two broken bones (−2 Mult cells) on every ordinary plot. */
  RESTLESS_DEAD,
  /** One burial less on every plot. */
  HARD_CLAY,
  /** Ossa's charms, goods and enchantments cost one soul more. */
  GREEDY_HANDS,
  /** Bosses ask for x1.25 more. */
  HUNGRY_EARTH,
  /** One charm slot less. */
  NARROW_GRAVE,
  /** One play less on boss plots, and score lines +15 % more. */
  THE_DEEP;

  /** @return 0 for the surface, 8 for the deep */
  public int depth() {
    return this.ordinal();
  }

  public String id() {
    return this.name().toLowerCase();
  }

  /** @return whether this depth includes the burden of {@code other} */
  public boolean has(Stake other) {
    return this.ordinal() >= other.ordinal();
  }

  public static Stake ofDepth(int depth) {
    Stake[] all = values();
    return all[Math.max(0, Math.min(all.length - 1, depth))];
  }

  public Stake next() {
    return ofDepth(this.depth() + 1);
  }

  public boolean isDeepest() {
    return this == values()[values().length - 1];
  }

  // ---- the numbers of a run --------------------------------------------------------------

  /** @return the factor on every score line */
  public double targetFactor() {
    double f = 1;
    if (this.has(DAMP_SOIL)) {
      f *= 1.15;
    }
    if (this.has(THE_DEEP)) {
      f *= 1.15;
    }
    return f;
  }

  /** @return the extra factor on a boss's score line */
  public double bossFactor() {
    return this.has(HUNGRY_EARTH) ? 1.25 : 1;
  }

  /** @return the souls a run starts with, given the usual amount */
  public int startSouls(int usual) {
    return this.has(THIN_PURSE) ? 0 : usual;
  }

  /** @return what a won plot pays more (negative: less) */
  public int rewardDelta() {
    return this.has(THIN_PURSE) ? -1 : 0;
  }

  /** @return what Ossa asks more for everything but rerolls and grinding */
  public int priceMarkup() {
    return this.has(GREEDY_HANDS) ? 1 : 0;
  }

  /** @return how many charm slots fewer the run has */
  public int ruleSlotsDelta() {
    return this.has(NARROW_GRAVE) ? -1 : 0;
  }

  // ---- every plot ------------------------------------------------------------------------

  @Override
  public void onTableStart(TableState table) {
    if (this.has(RESTLESS_DEAD) && table.offer().kind() != TableKind.BOSS) {
      table.scatter(CellType.MINUS, 2);
    }
  }

  @Override
  public int knocksDelta() {
    return this.has(HARD_CLAY) ? -1 : 0;
  }

  /** The Deep takes a play from bosses only: {@link TableState} asks this for boss plots. */
  public int bossPlaysDelta() {
    return this.has(THE_DEEP) ? -1 : 0;
  }
}
