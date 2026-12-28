package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;

/** The Collapse's relic: extra plays on every plot. */
public final class Keystone extends HouseRule {

  public Keystone() {
    super("keystone", Rarity.RELIC);
  }

  @Override
  public int playsDelta() {
    return this.tier() + 1;
  }

  @Override
  public Object[] state() {
    return new Object[] {this.playsDelta()};
  }
}
