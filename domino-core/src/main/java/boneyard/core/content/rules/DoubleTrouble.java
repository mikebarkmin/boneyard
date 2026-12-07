package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** xMult if a double was placed this play. (tier I to IV: see {@link HouseRule}) */
public final class DoubleTrouble extends HouseRule {

  public DoubleTrouble() {
    super("double_trouble", Rarity.UNCOMMON);
  }

  private double factor() {
    return this.tiered(1.5, 2, 2.75, 3.75);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (s.isDouble()) {
        ctx.timesMult(this.source(), this.factor(), s.first());
        return;
      }
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.factor()};
  }
}
