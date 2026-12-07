package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** The last play of every table gets xMult. (tier I to IV: see {@link HouseRule}) */
public final class LastCall extends HouseRule {

  public LastCall() {
    super("last_call", Rarity.RARE);
  }

  private double factor() {
    return this.tiered(3, 4, 6, 9);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.table().isLastPlay()) {
      ctx.timesMult(this.source(), this.factor(), null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.factor()};
  }
}
