package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** The Boneyard King's relic, only found in endless mode: x2 Mult on every play. */
public final class Crown extends HouseRule {

  public Crown() {
    super("crown", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    ctx.timesMult(this.source(), 2, null);
  }
}
