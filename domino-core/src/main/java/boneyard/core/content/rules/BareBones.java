package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.Inlay;
import boneyard.core.scoring.ScoreContext;

/** Gains x0.04 Mult for every plain stone placed: the plain Bone bag's engine, Reliquary's opposite. */
public final class BareBones extends HouseRule {

  private double factor = 1;

  public BareBones() {
    super("bare_bones", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    long plain = ctx.stones().stream().filter(p -> p.placement().stone().inlay() == Inlay.NONE).count();
    double next = this.factor + 0.04 * plain;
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
