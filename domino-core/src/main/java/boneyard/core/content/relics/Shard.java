package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** The Mirror's relic: patterns other than Domino score extra times if they scored last play. */
public final class Shard extends HouseRule {

  public Shard() {
    super("shard", Rarity.RELIC);
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    for (Pattern p : ctx.table().lastTriggered()) {
      if (p != Pattern.DOMINO) {
        ctx.repeat(p, ctx.repeats(p) + this.extraRepeats());
      }
    }
  }

  private int extraRepeats() {
    return this.tier() + 1;
  }

  @Override
  public Object[] state() {
    return new Object[] {this.extraRepeats()};
  }
}
