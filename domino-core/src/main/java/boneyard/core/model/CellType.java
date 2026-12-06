package boneyard.core.model;

/**
 * What a grid cell does when a stone half lands on it. Positive cells come from the shop, table
 * choices and rules; negative cells come from bosses.
 */
public enum CellType {
  NORMAL(0),
  /** +3 Mult. */
  BONUS(1),
  /** The half's pips count twice. */
  DOUBLE_PIP(1),
  /** +3 souls. */
  GOLD(1),
  /** The whole stone is scored twice. */
  ECHO(1),
  /** Random Mult between x0.5 and x3. */
  DICE(0),
  /** Nothing can be placed here. */
  WALL(-1),
  /** x0.5 Mult. */
  CURSE(-1),
  /** -2 Mult. */
  MINUS(-1),
  /** The stone placed here is destroyed after the table. */
  CRACKED(-1);

  private final int sign;

  CellType(int sign) {
    this.sign = sign;
  }

  public boolean isPositive() {
    return this.sign > 0;
  }

  public boolean isNegative() {
    return this.sign < 0;
  }

  /** @return the cell types the shop can sell as permanent upgrades */
  public static CellType[] shopTypes() {
    return new CellType[] {BONUS, DOUBLE_PIP, GOLD, ECHO};
  }
}
