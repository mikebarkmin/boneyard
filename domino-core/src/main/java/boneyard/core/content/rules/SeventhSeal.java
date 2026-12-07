package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.PatternDetector;
import boneyard.core.scoring.ScoreContext;

/** The Matador build's engine: grows by every joint that sums to 7. (tier I to IV: see {@link GrowingCharm}) */
public final class SeventhSeal extends GrowingCharm {

  public SeventhSeal() {
    super("seventh_seal", Rarity.UNCOMMON, 0.1);
  }

  @Override
  protected int units(ScoreContext ctx) {
    return ctx.triggered().contains(Pattern.MATADOR) ? PatternDetector.sevenJoints(ctx.stones()) : 0;
  }
}
