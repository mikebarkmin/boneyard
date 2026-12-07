package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** The Spinner build's engine: grows by every open end beyond three when Spinner scores. (tier I to IV: see {@link GrowingCharm}) */
public final class Crossroads extends GrowingCharm {

  public Crossroads() {
    super("crossroads", Rarity.UNCOMMON, 0.25);
  }

  @Override
  protected int units(ScoreContext ctx) {
    return ctx.triggered().contains(Pattern.SPINNER) ? Math.max(0, ctx.grid().ends().size() - 3) : 0;
  }
}
