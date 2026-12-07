package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.rules.JoinRules;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;

/** The Matador's relic: joints may also sum to 7, and x1.75 Mult whenever Matador scores. */
public final class Cape extends HouseRule {

  public Cape() {
    super("cape", Rarity.RELIC);
  }

  @Override
  public JoinRules joinRules(JoinRules rules) {
    return rules.withSeven(true);
  }

  @Override
  public void onScore(ScoreContext ctx) {
    if (ctx.triggered().contains(Pattern.MATADOR)) {
      ctx.timesMult(this.source(), this.factor(), null);
    }
  }

  private double factor() {
    return this.tiered(1.75, 1.9, 2.05, 2.25);
  }

  @Override
  public Object[] state() {
    return new Object[] {this.factor()};
  }
}
