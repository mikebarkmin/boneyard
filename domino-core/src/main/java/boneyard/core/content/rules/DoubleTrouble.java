package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** x1.5 Mult if a double was placed this play. */
public final class DoubleTrouble extends HouseRule {

  public DoubleTrouble() {
    super("double_trouble", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (s.isDouble()) {
        ctx.timesMult(this.source(), 1.5, s.first());
        return;
      }
    }
  }
}
