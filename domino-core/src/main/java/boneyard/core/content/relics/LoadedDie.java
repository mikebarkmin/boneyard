package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** The Gambler's relic: x1.35 Mult for every six among the halves you place. */
public final class LoadedDie extends HouseRule {

  public LoadedDie() {
    super("loaded_die", Rarity.RELIC);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      int sixes = (s.stone().top() == 6 ? 1 : 0) + (s.stone().bottom() == 6 ? 1 : 0);
      for (int i = 0; i < sixes; i++) {
        ctx.timesMult(this.source(), this.factor(), s.first());
      }
    }
  }

  private double factor() {
    return this.tiered(1.35, 1.4, 1.45, 1.5);
  }

  @Override
  public Object[] state() {
    return new Object[] {this.factor()};
  }
}
