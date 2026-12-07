package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.OpenEnd;
import boneyard.core.scoring.ScoreContext;

/** The Frost's relic: +2 Mult for every dead open end on the board. Frozen ends still count. */
public final class FrozenHeart extends HouseRule {

  public FrozenHeart() {
    super("frozen_heart", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (OpenEnd end : ctx.grid().ends()) {
      if (ctx.grid().isDead(end)) {
        ctx.addMult(this.source(), 2, end.pos());
      }
    }
  }
}
