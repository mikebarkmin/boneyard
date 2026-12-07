package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.rules.JoinRules;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** Stones may also join when the numbers sum to 7; Matador gives extra Mult. (tier I to IV: see {@link HouseRule}) */
public final class MatadorCode extends HouseRule {

  public MatadorCode() {
    super("matador_code", Rarity.UNCOMMON);
  }

  private int mult() {
    return this.tiered(3, 7, 12, 20);
  }

  @Override
  public JoinRules joinRules(JoinRules rules) {
    return rules.withSeven(true);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.triggered().contains(Pattern.MATADOR)) {
      ctx.addMult(this.source(), this.mult(), null);
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.mult()};
  }
}
