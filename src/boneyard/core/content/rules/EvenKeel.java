package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** Mult when every open end shows an even number. (tier I to IV: see {@link HouseRule}) */
public final class EvenKeel extends HouseRule {

  public EvenKeel() {
    super("even_keel", Rarity.COMMON);
  }

  private int mult() {
    return this.tiered(8, 16, 26, 40);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.grid().ends().size() >= 2 && ctx.grid().endValues().stream().allMatch(v -> v % 2 == 0)) {
      ctx.addMult(this.source(), this.mult(), null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
