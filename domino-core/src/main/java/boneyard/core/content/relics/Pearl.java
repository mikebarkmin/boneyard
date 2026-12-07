package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** The Purist's relic: every double you place gives +6 Mult and its pips once more as points. */
public final class Pearl extends HouseRule {

  public Pearl() {
    super("pearl", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (s.isDouble()) {
        ctx.addPoints(this.source(), s.stone().pips(), s.first());
        ctx.addMult(this.source(), this.mult(), s.first());
      }
    }
  }

  private int mult() {
    return this.tiered(6, 7, 8, 10);
  }

  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
