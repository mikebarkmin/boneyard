package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreContext;

/**
 * Gains x0.5 Mult every time a boss is beaten (it starts at x1, which does nothing). A charm that
 * grows over the run: bought early, it becomes the backbone of a build.
 */
public final class Ossuary extends HouseRule {

  private double factor = 1;

  public Ossuary() {
    super("ossuary", Rarity.RARE);
  }

  @Override
  public void onTableEnd(TableState table) {
    if (table.isWon() && table.offer().kind() == TableKind.BOSS) {
      this.factor += 0.5;
    }
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (this.factor > 1) {
      ctx.timesMult(this.source(), this.factor, null);
    }
  }

  @Override
  public Object[] state() {
    return new Object[] {Math.round(this.factor * 100) / 100.0};
  }
}
