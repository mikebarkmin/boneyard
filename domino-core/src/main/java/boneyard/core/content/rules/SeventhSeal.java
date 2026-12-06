package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.PatternDetector;
import boneyard.core.scoring.ScoreContext;

/** Gains x0.1 Mult for every joint that sums to 7: the Matador build's growing charm. */
public final class SeventhSeal extends HouseRule {

  private double factor = 1;

  public SeventhSeal() {
    super("seventh_seal", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    // it feeds first, so the play that feeds it already enjoys it; a preview changes nothing
    double next = this.factor + (ctx.triggered().contains(Pattern.MATADOR) ? 0.1 * PatternDetector.sevenJoints(ctx.stones()) : 0);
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
