package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Gains x0.05 Mult for every stone of a play in which Chain scores: the Chain build's growing charm. */
public final class FuneralProcession extends HouseRule {

  private double factor = 1;

  public FuneralProcession() {
    super("funeral_procession", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    // it feeds first, so the play that feeds it already enjoys it; a preview changes nothing
    double next = this.factor + (ctx.triggered().contains(Pattern.CHAIN) ? 0.05 * ctx.stones().size() : 0);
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
