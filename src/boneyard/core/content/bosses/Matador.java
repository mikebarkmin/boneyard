package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.Pos;
import boneyard.core.model.Restriction;
import boneyard.core.rules.JoinRules;
import boneyard.core.run.TableState;

/**
 * The Matador: stones may only join when the numbers sum to 7, and after every play he holds out
 * his cape: two cells in front of the play take only stones whose numbers sum to 7.
 */
public final class Matador extends Boss {

  public Matador() {
    super("matador");
  }

  @Override
  public JoinRules joinRules(JoinRules rules) {
    return new JoinRules(false, true);
  }

  @Override
  protected void change(TableState table, Pos p) {
    table.grid().cell(p).setRestriction(Restriction.SEVEN);
  }
}
