package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** The Chain build's engine: grows by every stone of a play in which Chain scores. (tier I to IV: see {@link GrowingCharm}) */
public final class FuneralProcession extends GrowingCharm {

  public FuneralProcession() {
    super("funeral_procession", Rarity.UNCOMMON, 0.05);
  }

  @Override
  protected int units(ScoreContext ctx) {
    return ctx.triggered().contains(Pattern.CHAIN) ? ctx.stones().size() : 0;
  }
}
