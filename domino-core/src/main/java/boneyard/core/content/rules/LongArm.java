package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;

/** One more stone per play, one knock less. */
public final class LongArm extends HouseRule {

  public LongArm() {
    super("long_arm", Rarity.UNCOMMON);
  }

  @Override
  public int stonesPerPlayDelta() {
    return 1;
  }

  @Override
  public int knocksDelta() {
    return -1;
  }
}
