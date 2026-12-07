package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.scoring.ScoreContext;

/** Rewards leaving room for the line to branch. */
public final class ForkedPath extends HouseRule {

  private static final long serialVersionUID = 1L;
  private static final int MAX_EXTRA_ENDS = 4;

  public ForkedPath() {
    super("forked_path", Rarity.UNCOMMON);
  }

  private double perEnd() {
    return this.tiered(0.3, 0.45, 0.65, 0.9);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    long live = ctx.grid().ends().stream().filter(end -> !ctx.grid().isDead(end)).count();
    long extra = Math.max(0, Math.min(MAX_EXTRA_ENDS, live - 2));
    ctx.timesMult(this.source(), 1 + this.perEnd() * extra, null);
  }

  @Override
  public Object[] state() {
    return new Object[] {this.perEnd(), MAX_EXTRA_ENDS};
  }
}
