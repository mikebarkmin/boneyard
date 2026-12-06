package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.rules.JoinRules;

/** Stones may also join when the numbers sum to 7 (Matador joints score the Matador pattern). */
public final class MatadorCode extends HouseRule {

  public MatadorCode() {
    super("matador_code", Rarity.UNCOMMON);
  }

  @Override
  public JoinRules joinRules(JoinRules rules) {
    return rules.withSeven(true);
  }
}
