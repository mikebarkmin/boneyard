package boneyard.core.content;

/**
 * A permanent rule change the player owns (up to five at once). Each rule is one small class in
 * {@code boneyard.core.content.rules}; names and descriptions live in the game's message files
 * under {@code rule.<id>.name} and {@code rule.<id>.desc}.
 */
public abstract class HouseRule implements Effect {

  private final String id;
  private final Rarity rarity;

  protected HouseRule(String id, Rarity rarity) {
    this.id = id;
    this.rarity = rarity;
  }

  public String id() {
    return this.id;
  }

  public Rarity rarity() {
    return this.rarity;
  }

  public int price() {
    return this.rarity.price;
  }

  /**
   * @return values the description shows, as {0}, {1} … in {@code rule.<id>.desc}: a charm that
   *     grows during the run shows how strong it is now
   */
  public Object[] state() {
    return new Object[0];
  }

  /** The step source for score animations. */
  protected String source() {
    return "rule." + this.id;
  }

  @Override
  public String toString() {
    return this.id;
  }
}
