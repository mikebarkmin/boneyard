package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreContext;

/** Mult for every table won this run. (tier I to IV: see {@link HouseRule}) */
public final class TallyMarks extends HouseRule {

  public TallyMarks() {
    super("tally_marks", Rarity.COMMON);
  }

  private int mult() {
    return this.tiered(1, 2, 3, 5);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int wins = ctx.table().run().stats().tablesWon();
    if (wins > 0) {
      ctx.addMult(this.source(), this.mult() * wins, null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
