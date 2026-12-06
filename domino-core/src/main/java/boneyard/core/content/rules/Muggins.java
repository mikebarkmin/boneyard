package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Fives scores twice, but the Bergen patterns are switched off. */
public final class Muggins extends HouseRule {

  public Muggins() {
    super("muggins", Rarity.UNCOMMON);
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    ctx.repeat(Pattern.FIVES, 2);
    ctx.disable(Pattern.BERGEN);
    ctx.disable(Pattern.DOUBLE_BERGEN);
    ctx.disable(Pattern.LOCK);
  }
}
