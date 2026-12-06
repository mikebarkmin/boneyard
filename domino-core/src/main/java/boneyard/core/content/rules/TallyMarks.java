package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreContext;

/** +1 Mult for every table won this run, counted from the moment it is bought. */
public final class TallyMarks extends HouseRule {

  private int wins;

  public TallyMarks() {
    super("tally_marks", Rarity.COMMON);
  }

  @Override
  public void onTableEnd(TableState table) {
    if (table.isWon()) {
      this.wins++;
    }
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (this.wins > 0) {
      ctx.addMult(this.source(), this.wins, null);
    }
  }

  @Override
  public Object[] state() {
    return new Object[] {this.wins};
  }
}
