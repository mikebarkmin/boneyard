package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.run.RunState;
import boneyard.core.scoring.ScoreContext;

/** xMult for every stone the hand holds fewer than seven: small hands become a strength. (tier I to IV: see {@link HouseRule}) */
public final class PaupersGrave extends HouseRule {

  public PaupersGrave() {
    super("paupers_grave", Rarity.UNCOMMON);
  }

  private double step() {
    return this.tiered(0.5, 0.75, 1.1, 1.6);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int fewer = RunState.BASE_HAND - ctx.table().handSize();
    if (fewer > 0) {
      ctx.timesMult(this.source(), 1 + this.step() * fewer, null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.step()};
  }
}
