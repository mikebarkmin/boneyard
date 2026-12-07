package boneyard.core.model;

import java.io.Serializable;

/**
 * One domino stone in the player's bag: two halves with 0 to 9 pips.
 *
 * <p>A stone is mutable on purpose: tools like the chisel change its pips and the shop adds
 * inlays, and those changes stay for the whole run. Placement on the grid stores the values the
 * stone had at that moment, see {@link PlacedStone}.
 */
public final class Stone implements Serializable {

  private static final long serialVersionUID = 1L;

  /** The highest number a half can show. */
  public static final int MAX_PIPS = 9;

  private final int id;
  private int top;
  private int bottom;
  private Inlay inlay = Inlay.NONE;
  /** Ghost pips on each half: each may count or not, so a 3 with one ghost pip is a 3 or a 4. */
  private int ghostTop;
  private int ghostBottom;
  /** Extra points this stone gives whenever it is scored (from effects like the Boneyard Rat). */
  private int bonus;

  public Stone(int id, int top, int bottom) {
    this.id = id;
    this.top = clamp(top);
    this.bottom = clamp(bottom);
  }

  private static int clamp(int pips) {
    return Math.max(0, Math.min(MAX_PIPS, pips));
  }

  public int id() {
    return this.id;
  }

  public int top() {
    return this.top;
  }

  public int bottom() {
    return this.bottom;
  }

  public void setPips(int top, int bottom) {
    this.top = clamp(top);
    this.bottom = clamp(bottom);
    this.setGhosts(this.ghostTop, this.ghostBottom);   // no more than 9 pips on a half
  }

  public int pips() {
    return this.top + this.bottom;
  }

  public int ghostTop() {
    return this.ghostTop;
  }

  public int ghostBottom() {
    return this.ghostBottom;
  }

  /** @return whether a half may count more than one number */
  public boolean hasGhosts() {
    return this.ghostTop + this.ghostBottom > 0;
  }

  /**
   * Tattoos a ghost pip on each half that still has room (a half holds at most 9 pips).
   *
   * @return whether any half got one
   */
  public boolean addGhostPip() {
    boolean any = false;
    if (this.top + this.ghostTop < MAX_PIPS) {
      this.ghostTop++;
      any = true;
    }
    if (this.bottom + this.ghostBottom < MAX_PIPS) {
      this.ghostBottom++;
      any = true;
    }
    return any;
  }

  public void setGhosts(int top, int bottom) {
    this.ghostTop = Math.max(0, Math.min(MAX_PIPS - this.top, top));
    this.ghostBottom = Math.max(0, Math.min(MAX_PIPS - this.bottom, bottom));
  }

  /** @return the numbers the top half may count: its pips, plus none, some or all of its ghost pips */
  public int[] topValues() {
    return range(this.top, this.ghostTop);
  }

  public int[] bottomValues() {
    return range(this.bottom, this.ghostBottom);
  }

  private static int[] range(int pips, int ghosts) {
    int[] r = new int[ghosts + 1];
    for (int i = 0; i <= ghosts; i++) {
      r[i] = pips + i;
    }
    return r;
  }

  public boolean isDouble() {
    return this.top == this.bottom;
  }

  public Inlay inlay() {
    return this.inlay;
  }

  public void setInlay(Inlay inlay) {
    this.inlay = inlay == null ? Inlay.NONE : inlay;
  }

  public int bonus() {
    return this.bonus;
  }

  public void addBonus(int points) {
    this.bonus += points;
  }

  /** @return the smaller number first, e.g. "2|5", as used for asset names */
  public String key() {
    return Math.min(this.top, this.bottom) + "_" + Math.max(this.top, this.bottom);
  }

  @Override
  public String toString() {
    return "[" + this.top + (this.ghostTop > 0 ? "+" + this.ghostTop + "g" : "") + "|" + this.bottom
        + (this.ghostBottom > 0 ? "+" + this.ghostBottom + "g" : "") + (this.inlay == Inlay.NONE ? "" : " " + this.inlay) + "]";
  }
}
