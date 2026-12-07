package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** Mult for every stone placed this play after the first. (tier I to IV: see {@link HouseRule}) */
public final class DominoEffect extends HouseRule {

  public DominoEffect() {
    super("domino_effect", Rarity.COMMON);
  }

  private int mult() {
    return this.tiered(3, 6, 10, 15);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int extra = ctx.stones().size() - 1;
    if (extra > 0) {
      ctx.addMult(this.source(), this.mult() * extra, null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
