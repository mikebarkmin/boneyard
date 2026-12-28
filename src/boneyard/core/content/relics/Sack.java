package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.run.TableState;

/** The Hoarder's relic: one stone more in your hand and extra souls for every plot you win. */
public final class Sack extends HouseRule {

  public Sack() {
    super("sack", Rarity.RELIC);
  }

  @Override
  public int handSizeDelta() {
    return 1;
  }

  @Override
  public void onTableEnd(TableState table) {
    if (table.isWon()) {
      table.run().addSouls(this.extraSouls());
    }
  }

  private int extraSouls() {
    return this.tier() + 1;
  }

  @Override
  public Object[] state() {
    return new Object[] {this.extraSouls()};
  }
}
