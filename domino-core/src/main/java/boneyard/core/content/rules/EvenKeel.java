package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** +8 Mult when every open end shows an even number. */
public final class EvenKeel extends HouseRule {

  public EvenKeel() {
    super("even_keel", Rarity.COMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.grid().ends().size() >= 2 && ctx.grid().endValues().stream().allMatch(v -> v % 2 == 0)) {
      ctx.addMult(this.source(), 8, null);
    }
  }
}
