package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** The Mirror's relic, the boss turned around: a pattern that scored last play scores twice. */
public final class Shard extends HouseRule {

  public Shard() {
    super("shard", Rarity.RELIC);
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    for (Pattern p : ctx.table().lastTriggered()) {
      if (p != Pattern.DOMINO) {
        ctx.repeat(p, 2);
      }
    }
  }
}
