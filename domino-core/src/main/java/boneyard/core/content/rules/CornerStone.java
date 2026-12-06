package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** Every placed stone where the line turns a corner gives +4 Mult. */
public final class CornerStone extends HouseRule {

  public CornerStone() {
    super("corner_stone", Rarity.COMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (s.placement().isTurn()) {
        ctx.addMult(this.source(), 4, s.first());
      }
    }
  }
}
