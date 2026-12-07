package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** xMult for every pattern that scored this play: combos multiply. (tier I to IV: see {@link HouseRule}) */
public final class GraveChoir extends HouseRule {

  public GraveChoir() {
    super("grave_choir", Rarity.UNCOMMON);
  }

  private double factor() {
    return this.tiered(1.35, 1.55, 1.8, 2.2);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (int i = 0; i < ctx.triggered().size(); i++) {
      ctx.timesMult(this.source(), this.factor(), null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.factor()};
  }
}
