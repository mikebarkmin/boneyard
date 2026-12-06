package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.ScoreContext;

/** Every double placed gives +4 Mult. */
public final class Sniff extends HouseRule {

  public Sniff() {
    super("sniff", Rarity.COMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone s : ctx.stones()) {
      if (s.isDouble()) {
        ctx.addMult(this.source(), 4, s.first());
      }
    }
  }
}
