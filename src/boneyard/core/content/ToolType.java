package boneyard.core.content;

/** Single-use tools, used during a table. Some need a selected stone from the hand. */
public enum ToolType {
  /** +1 pip on both halves of a stone (up to 9). */
  CHISEL(true, 3),
  /** Destroys a stone for good: thins the bag. */
  SAW(true, 3),
  /** Levels up the pattern that triggered last (Fives if none did yet). */
  CHALK(false, 4),
  /** Turns three random normal cells into bonus cells for this table. */
  PAINT(false, 3),
  /** Removes every negative cell and restriction from the grid. */
  SCRUB(false, 4),
  /** Gives a stone a gold inlay. */
  GILD(true, 4),
  /** Grave mould: the stone rots (Inlay.ROTTEN). */
  MOULD(true, 4),
  /** Throws the hand back and draws a new one, without using a knock. */
  SHUFFLE(false, 3),
  /** Ossa's ghost needle: a ghost pip on each half of a stone (it may count or not). */
  NEEDLE(true, 4);

  public final boolean needsStone;
  public final int price;

  ToolType(boolean needsStone, int price) {
    this.needsStone = needsStone;
    this.price = price;
  }

  public String id() {
    return this.name().toLowerCase();
  }
}
