package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.run.RunState;
import boneyard.core.scoring.ScoreContext;

/**
 * x0.5 Mult for every stone the hand holds fewer than seven: the small hands of the Ebony and Ghost
 * bags become a strength (and Heavy Hand its rival).
 */
public final class PaupersGrave extends HouseRule {

  public PaupersGrave() {
    super("paupers_grave", Rarity.UNCOMMON);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int fewer = RunState.BASE_HAND - ctx.table().handSize();
    if (fewer > 0) {
      ctx.timesMult(this.source(), 1 + 0.5 * fewer, null);
    }
  }
}
