package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** Every double placed gives Mult. (tier I to IV: see {@link HouseRule}) */
public final class Sniff extends HouseRule {

  public Sniff() {
    super("sniff", Rarity.COMMON);
  }

  private int mult() {
    return this.tiered(4, 8, 13, 20);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (s.isDouble()) {
        ctx.addMult(this.source(), this.mult(), s.first());
      }
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
