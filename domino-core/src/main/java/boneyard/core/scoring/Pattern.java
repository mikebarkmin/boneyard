package boneyard.core.scoring;

/**
 * The scoring patterns, checked after every play. They are the domino version of poker hands:
 * each one gives points and Mult, and each can be levelled up in the shop.
 *
 * <p>Most patterns look at the open ends of the board, which is what makes steering the ends
 * the core skill of the game.
 */
public enum Pattern {
  /** The open ends sum to a multiple of 5 (the classic "All Fives"/"Muggins" rule). */
  FIVES(0, 2, 0, 2),
  /** Two open ends show the same number (the classic "Bergen" rule). */
  BERGEN(20, 2, 15, 2),
  /** Like Bergen, and one of those ends belongs to a double. */
  DOUBLE_BERGEN(35, 3, 20, 2),
  /** Three or more open ends, all showing the same number. */
  LOCK(60, 5, 30, 3),
  /** Three or more stones placed in one line in a single play. */
  CHAIN(30, 3, 20, 2),
  /** Four or more open ends at once. */
  SPINNER(25, 2, 15, 2),
  /** All open ends show 0. */
  BLANK_WALL(50, 4, 25, 3),
  /** The boneyard is empty and the last stone of the hand was played: "Domino!". */
  DOMINO(100, 8, 50, 4),
  /** For every joint this play whose numbers sum to 7 (needs Matador rules). */
  MATADOR(5, 1, 5, 1);

  private final int basePoints;
  private final int baseMult;
  private final int pointsPerLevel;
  private final int multPerLevel;

  Pattern(int basePoints, int baseMult, int pointsPerLevel, int multPerLevel) {
    this.basePoints = basePoints;
    this.baseMult = baseMult;
    this.pointsPerLevel = pointsPerLevel;
    this.multPerLevel = multPerLevel;
  }

  /**
   * @param level the pattern's level, 1 or more
   * @param endSum the sum of the open ends (only Fives uses it)
   * @return the points the pattern gives
   */
  public int points(int level, int endSum) {
    if (this == FIVES) {
      return endSum * (1 + level);
    }
    return this.basePoints + (level - 1) * this.pointsPerLevel;
  }

  public int mult(int level) {
    return this.baseMult + (level - 1) * this.multPerLevel;
  }
}
