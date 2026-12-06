package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.Inlay;
import boneyard.core.scoring.ScoreContext;

/** x0.3 Mult for every enchanted stone in the bag: the stone build's multiplier, it grows with the bag. */
public final class Reliquary extends HouseRule {

  public Reliquary() {
    super("reliquary", Rarity.UNCOMMON);
  }

  private double factor(ScoreContext ctx) {
    return 1 + 0.3 * ctx.table().run().bag().stream().filter(s -> s.inlay() != Inlay.NONE).count();
  }

  @Override
  public void onScore(ScoreContext ctx) {
    double f = this.factor(ctx);
    if (f > 1) {
      ctx.timesMult(this.source(), f, null);
    }
  }
}
