package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** Fives also triggers when the open ends sum to a multiple of 3. */
public final class AllThrees extends HouseRule {

  public AllThrees() {
    super("all_threes", Rarity.UNCOMMON);
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    ctx.setFivesOnThrees(true);
  }
}
