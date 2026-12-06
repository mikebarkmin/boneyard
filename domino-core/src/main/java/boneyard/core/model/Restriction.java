package boneyard.core.model;

/** Which stones a restricted cell accepts. */
public enum Restriction {
  NONE,
  DOUBLES,
  EVEN,
  LOW,
  SEVEN;

  /** @return whether a stone counted as {@code a} and {@code b} may be placed on a cell with this restriction */
  public boolean accepts(int a, int b) {
    return switch (this) {
      case NONE -> true;
      case DOUBLES -> a == b;
      case EVEN -> a % 2 == 0 && b % 2 == 0;
      case LOW -> a <= 3 && b <= 3;
      case SEVEN -> a + b == 7;
    };
  }

  /** @return whether the stone, as printed, may be placed on a cell with this restriction */
  public boolean accepts(Stone stone) {
    return this.accepts(stone.top(), stone.bottom());
  }
}
