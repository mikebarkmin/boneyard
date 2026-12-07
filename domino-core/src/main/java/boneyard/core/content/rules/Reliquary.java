package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.Inlay;
import boneyard.core.scoring.ScoreContext;

/** xMult for every enchanted stone in the bag: the stone build's multiplier. (tier I to IV: see {@link HouseRule}) */
public final class Reliquary extends HouseRule {

  public Reliquary() {
    super("reliquary", Rarity.UNCOMMON);
  }

  private double step() {
    return this.tiered(0.3, 0.45, 0.65, 1.0);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    long enchanted = ctx.table().run().bag().stream().filter(s -> s.inlay() != Inlay.NONE).count();
    if (enchanted > 0) {
      ctx.timesMult(this.source(), 1 + this.step() * enchanted, null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.step()};
  }
}
