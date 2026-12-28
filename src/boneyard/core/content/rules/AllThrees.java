package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Fives also triggers on multiples of 3, and gives extra Mult when it scores. (tier I to IV: see {@link HouseRule}) */
public final class AllThrees extends HouseRule {

  public AllThrees() {
    super("all_threes", Rarity.UNCOMMON);
  }

  private int mult() {
    return this.tiered(2, 5, 9, 15);
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    ctx.setFivesOnThrees(true);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.triggered().contains(Pattern.FIVES)) {
      ctx.addMult(this.source(), this.mult(), null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
