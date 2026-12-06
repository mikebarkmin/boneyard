package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** +3 Mult for every stone placed this play after the first. */
public final class DominoEffect extends HouseRule {

  public DominoEffect() {
    super("domino_effect", Rarity.COMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int extra = ctx.stones().size() - 1;
    if (extra > 0) {
      ctx.addMult(this.source(), 3 * extra, null);
    }
  }
}
