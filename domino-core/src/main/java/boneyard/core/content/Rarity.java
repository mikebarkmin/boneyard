package boneyard.core.content;

/**
 * How rare a charm is: how often its tier comes up on Ossa's counter, and what it costs. The shop
 * first rolls a tier by {@link #weight} (the classic curve: 55 % common, 30 % uncommon, 12 % rare,
 * 3 % epic, however many charms each tier holds), then picks a charm within it.
 */
public enum Rarity {
  COMMON(5, 55),
  UNCOMMON(7, 30),
  RARE(9, 12),
  EPIC(11, 3),
  /** A boss relic: never in the shop, only chosen after a boss. */
  RELIC(0, 0);

  public final int price;
  /** The tier's share of the charms offered, in percent. */
  public final int weight;

  Rarity(int price, int weight) {
    this.price = price;
    this.weight = weight;
  }
}
