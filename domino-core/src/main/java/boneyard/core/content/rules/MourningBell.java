package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** A short play can preserve valuable open ends and save a stone for later. */
public final class MourningBell extends HouseRule {

  private static final long serialVersionUID = 1L;

  public MourningBell() {
    super("mourning_bell", Rarity.UNCOMMON);
  }

  private double factor() {
    return this.tiered(1.65, 2.2, 2.9, 3.8);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.stones().size() == 2) {
      ctx.timesMult(this.source(), this.factor(), null);
    }
  }

  @Override
  public Object[] state() {
    return new Object[] {this.factor()};
  }
}
