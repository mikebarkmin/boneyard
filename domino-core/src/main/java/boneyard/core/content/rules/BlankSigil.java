package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.PlacedStone;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Gives blank stones a scoring role while the Blank Wall build comes together. */
public final class BlankSigil extends HouseRule {

  private static final long serialVersionUID = 1L;

  public BlankSigil() {
    super("blank_sigil", Rarity.COMMON);
  }

  private int perBlank() {
    return this.tiered(12, 18, 26, 38);
  }

  private double factor() {
    return this.tiered(1.8, 2.3, 3.0, 4.0);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    for (PlacedStone placed : ctx.stones()) {
      if (placed.valueAt(placed.first()) == 0) {
        ctx.addPoints(this.source(), this.perBlank(), placed.first());
      }
      if (placed.valueAt(placed.second()) == 0) {
        ctx.addPoints(this.source(), this.perBlank(), placed.second());
      }
    }
    if (ctx.triggered().contains(Pattern.BLANK_WALL)) {
      ctx.timesMult(this.source(), this.factor(), null);
    }
  }

  @Override
  public Object[] state() {
    return new Object[] {this.perBlank(), this.factor()};
  }
}
