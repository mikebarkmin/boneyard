package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.Stone;
import boneyard.core.run.TableState;
import java.util.List;

/** For every stone you knock away, a random stone in your bag gains +2 points for good. */
public final class BoneyardRat extends HouseRule {

  public BoneyardRat() {
    super("boneyard_rat", Rarity.UNCOMMON);
  }

  @Override
  public void onKnock(TableState table, List<Stone> knocked) {
    List<Stone> bag = table.run().bag();
    for (int i = 0; i < knocked.size() && !bag.isEmpty(); i++) {
      bag.get(table.random().nextInt(bag.size())).addBonus(2);
    }
  }
}
