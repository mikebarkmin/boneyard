package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;

/** More stones per play; on tiers I and III one knock less. (tier I to IV: see {@link HouseRule}) */
public final class LongArm extends HouseRule {

  public LongArm() {
    super("long_arm", Rarity.UNCOMMON);
  }

  @Override
  public int stonesPerPlayDelta() {
    return this.tiered(1, 1, 2, 2);
  }

  @Override
  public int knocksDelta() {
    return this.tiered(-1, 0, -1, 0);
  }
  @Override
  public Object[] state() {
    return new Object[] {3 + this.stonesPerPlayDelta()};
  }
}
