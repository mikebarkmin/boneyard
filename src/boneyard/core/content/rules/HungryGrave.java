package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** The Fives build's engine: grows every time Fives scores. (tier I to IV: see {@link GrowingCharm}) */
public final class HungryGrave extends GrowingCharm {

  public HungryGrave() {
    super("hungry_grave", Rarity.UNCOMMON, 0.1);
  }

  @Override
  protected int units(ScoreContext ctx) {
    return ctx.triggered().contains(Pattern.FIVES) ? 1 : 0;
  }
}
