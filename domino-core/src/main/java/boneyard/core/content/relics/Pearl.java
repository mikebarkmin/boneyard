package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** The Purist's relic: every double you place gives +4 Mult and its pips once more as points. */
public final class Pearl extends HouseRule {

  public Pearl() {
    super("pearl", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (s.isDouble()) {
        ctx.addPoints(this.source(), s.stone().pips(), s.first());
        ctx.addMult(this.source(), 4, s.first());
      }
    }
  }
}
