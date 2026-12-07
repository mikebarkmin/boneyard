package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;

/** The Collapse's relic: one play more on every plot. */
public final class Keystone extends HouseRule {

  public Keystone() {
    super("keystone", Rarity.RELIC);
  }

  @Override
  public int playsDelta() {
    return 1;
  }
}
