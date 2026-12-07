package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Fives scores more than once, but the Bergen patterns are switched off. (tier I to IV: see {@link HouseRule}) */
public final class Muggins extends HouseRule {

  public Muggins() {
    super("muggins", Rarity.UNCOMMON);
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    ctx.repeat(Pattern.FIVES, this.times());
    ctx.disable(Pattern.BERGEN);
    ctx.disable(Pattern.DOUBLE_BERGEN);
    ctx.disable(Pattern.LOCK);
  }

  private int times() {
    return this.tiered(2, 3, 4, 5);
  }
  @Override
  public Object[] state() {
    return new Object[] {this.times()};
  }
}
