package boneyard.core.content;

/**
 * A permanent rule change the player owns (up to five at once). Each rule is one small class in
 * {@code boneyard.core.content.rules}; names and descriptions live in the game's message files
 * under {@code rule.<id>.name} and {@code rule.<id>.desc}.
 *
 * <p>Charms come in four tiers (I to IV). Two charms of the same kind and tier merge into one of
 * the next tier (see {@link boneyard.core.run.RunState#addRule}), with stronger numbers. The build
 * charms also grow a little each time their pattern scores, faster on a higher tier; a merge keeps
 * the growth of both.
 */
public abstract class HouseRule implements Effect {

  /** The highest tier. */
  public static final int MAX_TIER = 4;
  /** What a charm of tier 1 to 4 costs, as a multiple of its rarity's price: the copies in it. */
  private static final int[] COPIES = {1, 2, 4, 8};

  private final String id;
  private final Rarity rarity;
  private int tier = 1;
  /** What a growing charm has gained by being played (in its own unit); kept through merges. */
  private double grown;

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

  /** @return the tier, 1 to {@link #MAX_TIER} */
  public int tier() {
    return this.tier;
  }

  /** @return this charm, set to a tier (1 to {@link #MAX_TIER}) */
  public HouseRule withTier(int tier) {
    this.tier = Math.max(1, Math.min(MAX_TIER, tier));
    return this;
  }

  /** @return whether this charm and the other merge into one of the next tier */
  public boolean mergesWith(HouseRule other) {
    return other != this && other.id.equals(this.id) && other.tier == this.tier && this.tier < MAX_TIER
        && this.rarity != Rarity.RELIC;
  }

  /** Raises this charm one tier: what a merge does to the one that stays. */
  public void raiseTier() {
    this.withTier(this.tier + 1);
  }

  /** Merges the other one into this: one tier up, and the growth of both stays. */
  public void absorb(HouseRule other) {
    this.grown += other.grown;
    this.raiseTier();
  }

  /** @return what this charm has gained by being played */
  protected final double grown() {
    return this.grown;
  }

  /** A growing charm gains something; a preview of a play changes nothing. */
  protected final void grow(double by, boolean preview) {
    if (!preview) {
      this.grown += by;
    }
  }

  /** @return the price: the rarity's price for every tier-I copy it holds */
  public int price() {
    return this.rarity.price * COPIES[this.tier - 1];
  }

  /**
   * @return values the description shows, as {0}, {1} … in {@code rule.<id>.desc}: the numbers of
   *     the charm's tier
   */
  public Object[] state() {
    return new Object[0];
  }

  /** @return the value for this charm's tier, out of one per tier (I to IV) */
  protected final double tiered(double... perTier) {
    return perTier[this.tier - 1];
  }

  /** @return the value for this charm's tier, out of one per tier (I to IV) */
  protected final int tiered(int... perTier) {
    return perTier[this.tier - 1];
  }

  /** The step source for score animations. */
  protected String source() {
    return "rule." + this.id;
  }

  @Override
  public String toString() {
    return this.id;
  }

  /**
   * The charm in a save file. Public fields: the save format writes them as JSON. The instance
   * comes from the registries ({@code HouseRules} for charms, {@code Relics} for relics); this
   * holds what an instance carries beyond its id. {@code burials} and {@code used} are the state
   * of the few charms that count within a table (see their {@link #saveTo} overrides).
   */
  public static final class Saved {
    public String id;
    public int tier = 1;
    public double grown;
    public int burials;
    public int used;
  }

  /** @return this charm as save data */
  public final Saved save() {
    Saved saved = new Saved();
    saved.id = this.id;
    saved.tier = this.tier;
    saved.grown = this.grown;
    this.saveTo(saved);
    return saved;
  }

  /** Sets this charm's state from its save data; the instance comes from the registries. */
  public final void restore(Saved saved) {
    this.withTier(saved.tier);
    this.grown = saved.grown;
    this.restoreFrom(saved);
  }

  /** Fills the charm's own state into the save data; charms with one override this. */
  protected void saveTo(Saved saved) {}

  /** Reads the charm's own state back from the save data. */
  protected void restoreFrom(Saved saved) {}
}
