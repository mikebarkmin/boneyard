package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** The Gambler's relic: x1.25 Mult for every six among the halves you place. */
public final class LoadedDie extends HouseRule {

  public LoadedDie() {
    super("loaded_die", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      int sixes = (s.stone().top() == 6 ? 1 : 0) + (s.stone().bottom() == 6 ? 1 : 0);
      for (int i = 0; i < sixes; i++) {
        ctx.timesMult(this.source(), 1.25, s.first());
      }
    }
  }
}
