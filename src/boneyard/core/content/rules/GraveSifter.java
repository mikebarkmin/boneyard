package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.Stone;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** Turns each burial action into a bonus for the remaining plays of the plot. */
public final class GraveSifter extends HouseRule {

  private int burials;

  public GraveSifter() {
    super("grave_sifter", Rarity.RARE);
  }

  private double perBurial() {
    return this.tiered(0.38, 0.55, 0.78, 1.05);
  }

  private double factor() {
    return 1 + this.perBurial() * this.burials;
  }

  @Override
  public void onTableStart(TableState table) {
    this.burials = 0;
  }

  @Override
  public void onKnock(TableState table, List<Stone> knocked) {
    this.burials++;
  }

  @Override
  public void onScore(ScoreContext ctx) {
    ctx.timesMult(this.source(), this.factor(), null);
  }

  @Override
  public Object[] state() {
    return new Object[] {this.perBurial()};
  }

  @Override
  protected void saveTo(Saved saved) {
    saved.burials = this.burials;
  }

  @Override
  protected void restoreFrom(Saved saved) {
    this.burials = saved.burials;
  }
}
