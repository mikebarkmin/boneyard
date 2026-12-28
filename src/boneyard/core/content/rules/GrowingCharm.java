package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/**
 * A build's engine: one xMult that grows a little every time its pattern scores, and applies to
 * every play once it is above x1. At tier I it starts at x1; a higher tier starts higher and grows
 * faster. A merge keeps the growth of both charms (see {@link HouseRule#absorb}).
 */
abstract class GrowingCharm extends HouseRule {

  /** Where the factor starts, by tier. */
  private static final double[] START = {1, 1.3, 1.7, 2.3};
  /** How much faster a tier grows than tier I. */
  private static final double[] SPEED = {1, 1.3, 1.7, 2.3};

  private final double perUnit;

  /**
   * @param perUnit what tier I gains for each unit {@link #units} counts in a play
   */
  GrowingCharm(String id, Rarity rarity, double perUnit) {
    super(id, rarity);
    this.perUnit = perUnit;
  }

  /** @return how many units this play feeds the charm (0 if its pattern did not score) */
  protected abstract int units(ScoreContext ctx);

  private double growth() {
    return this.perUnit * this.tiered(SPEED);
  }

  private double factor() {
    return this.tiered(START) + this.grown();
  }

  @Override
  public void onScore(ScoreContext ctx) {
    // it feeds first, so the play that feeds it already enjoys it; a preview changes nothing
    double gain = this.units(ctx) * this.growth();
    this.grow(gain, ctx.isPreview());
    double f = this.factor() + (ctx.isPreview() ? gain : 0);
    if (f > 1) {
      ctx.timesMult(this.source(), f, null);
    }
  }

  @Override
  public Object[] state() {
    return new Object[] {Math.round(this.factor() * 100) / 100.0, Math.round(this.growth() * 1000) / 1000.0};
  }
}
