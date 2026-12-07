package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** The Accountant's relic: a capped Mult bonus that rises with the souls you hold. */
public final class Ledger extends HouseRule {

  public Ledger() {
    super("ledger", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    ctx.timesMult(this.source(), Math.min(this.cap(), 1 + this.rate() * ctx.table().run().souls()), null);
  }

  private double rate() {
    return this.tiered(0.08, 0.09, 0.10, 0.12);
  }

  private double cap() {
    return this.tiered(3.0, 3.25, 3.5, 4.0);
  }

  @Override
  public Object[] state() {
    return new Object[] {this.rate(), this.cap()};
  }
}
