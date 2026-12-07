package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreContext;

/** xMult for every boss beaten this run: weak in the first crypt, the backbone of a build later. (tier I to IV: see {@link HouseRule}) */
public final class Ossuary extends HouseRule {

  public Ossuary() {
    super("ossuary", Rarity.RARE);
  }

  private double step() {
    return this.tiered(0.5, 0.75, 1.1, 1.6);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    int bosses = ctx.table().run().stats().bossesBeaten();
    if (bosses > 0) {
      ctx.timesMult(this.source(), 1 + this.step() * bosses, null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.step()};
  }
}
