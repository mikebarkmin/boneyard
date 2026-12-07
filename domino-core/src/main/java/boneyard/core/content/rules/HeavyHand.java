package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;

/** A bigger hand. (tier I to IV: see {@link HouseRule}) */
public final class HeavyHand extends HouseRule {

  public HeavyHand() {
    super("heavy_hand", Rarity.UNCOMMON);
  }

  @Override
  public int handSizeDelta() {
    return this.tiered(1, 2, 3, 4);
  }
  @Override
  public Object[] state() {
    return new Object[] {this.handSizeDelta()};
  }
}
