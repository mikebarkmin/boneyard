package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Gains x0.15 Mult every time Bergen, Double Bergen or Lock scores: the Bergen build's growing charm. */
public final class Mourners extends HouseRule {

  private double factor = 1;

  public Mourners() {
    super("mourners", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    // it feeds first, so the play that feeds it already enjoys it; a preview changes nothing
    double next = this.factor + 0.15 * ctx.triggered().stream().filter(p -> p == Pattern.BERGEN || p == Pattern.DOUBLE_BERGEN || p == Pattern.LOCK).count();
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
