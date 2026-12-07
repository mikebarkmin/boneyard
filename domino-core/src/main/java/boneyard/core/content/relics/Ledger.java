package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** The Accountant's relic: x0.05 Mult for every soul you hold, up to x3. Saving up pays. */
public final class Ledger extends HouseRule {

  public Ledger() {
    super("ledger", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    ctx.timesMult(this.source(), factor(ctx.table().run().souls()), null);
  }

  static double factor(int souls) {
    return Math.min(3, 1 + 0.05 * souls);
  }
}
