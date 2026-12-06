package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;

/** +1 hand size. */
public final class HeavyHand extends HouseRule {

  public HeavyHand() {
    super("heavy_hand", Rarity.UNCOMMON);
  }

  @Override
  public int handSizeDelta() {
    return 1;
  }
}
