package boneyard.core.model;

/**
 * A permanent upgrade on a single stone. The view shows each inlay as a shader material.
 */
public enum Inlay {
  /** A plain stone. */
  NONE,
  /** +2 souls every time the stone is scored. */
  GOLD,
  /** Rotten: x2 Mult when scored; 1 in 4 chance to crumble to dust (it leaves the bag after the plot). */
  ROTTEN,
  /** Ignores negative cells: curses, minus cells, cracks and restrictions. */
  IRON,
  /** Joins any open end, whatever its number. */
  WILD,
  /** +5 points for every stone touching it on the grid. */
  EMBER,
  /** 1 in 3 chance for +8 Mult. */
  LUCKY,
  /** Scores the pips and inlay of the earlier stone this stone joins. */
  WAKE
}
