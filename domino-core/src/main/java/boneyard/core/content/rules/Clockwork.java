package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** Every third play of a table gets xMult. (tier I to IV: see {@link HouseRule}) */
public final class Clockwork extends HouseRule {

  public Clockwork() {
    super("clockwork", Rarity.UNCOMMON);
  }

  private double factor() {
    return this.tiered(2, 2.5, 3.25, 4.5);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.table().playNumber() % 3 == 0) {
      ctx.timesMult(this.source(), this.factor(), null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.factor()};
  }
}
