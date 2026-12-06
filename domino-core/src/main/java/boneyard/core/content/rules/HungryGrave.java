package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Gains x0.1 Mult every time Fives scores, for the rest of the run. */
public final class HungryGrave extends HouseRule {

  private double factor = 1;

  public HungryGrave() {
    super("hungry_grave", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    // it feeds first, so the play that feeds it already enjoys it; a preview changes nothing
    double next = ctx.triggered().contains(Pattern.FIVES) ? this.factor + 0.1 : this.factor;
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
