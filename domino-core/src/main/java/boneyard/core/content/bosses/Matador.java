package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.rules.JoinRules;

/** The Matador: stones may only join when the numbers sum to 7. */
public final class Matador extends Boss {

  public Matador() {
    super("matador");
  }

  @Override
  public JoinRules joinRules(JoinRules rules) {
    return new JoinRules(false, true);
  }
}
