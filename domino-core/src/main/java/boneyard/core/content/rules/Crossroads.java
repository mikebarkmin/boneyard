package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Gains x0.2 Mult for every open end beyond three whenever Spinner scores: the Spinner build's engine. */
public final class Crossroads extends HouseRule {

  private double factor = 1;

  public Crossroads() {
    super("crossroads", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int beyond = Math.max(0, ctx.grid().ends().size() - 3);
    double next = this.factor + (ctx.triggered().contains(Pattern.SPINNER) ? 0.2 * beyond : 0);
    if (next > 1) {
      ctx.timesMult(this.source(), next, null);
    }
    if (!ctx.isPreview()) {
      this.factor = next;
    }
  }

  @Override
  public Object[] state() {
    return new Object[] {Math.round(this.factor * 100) / 100.0};
  }
}
