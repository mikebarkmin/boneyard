package boneyard.core.content;

/** How often a house rule appears in the shop, and what it costs. */
public enum Rarity {
  COMMON(5, 60),
  UNCOMMON(7, 30),
  RARE(9, 10),
  /** A boss relic: never in the shop, only chosen after a boss. */
  RELIC(0, 0);

  public final int price;
  /** Relative chance to be offered. */
  public final int weight;

  Rarity(int price, int weight) {
    this.price = price;
    this.weight = weight;
  }
}
