package boneyard.core.run;

import boneyard.core.model.Stone;
import boneyard.core.model.StoneCache;
import java.util.HashMap;
import java.util.Map;

/**
 * The objects already rebuilt while a save is read: one instance per stone and per shop offer, so
 * that every reference stays the same object (a stone in the bag and on the grid, a held offer in
 * the run and on the counter).
 */
public final class Restore {

  private final StoneCache stones = new StoneCache();
  private final Map<Integer, ShopItem> items = new HashMap<>();

  /** @return the stone of this save data, shared with every other reference to it */
  public Stone stone(Stone.Saved saved) {
    return this.stones.get(saved);
  }

  /** @return the stone cache, for the model classes that rebuild stones themselves */
  public StoneCache stones() {
    return this.stones;
  }

  /** @return the offer of this save data, shared with every other reference to it */
  public ShopItem item(ShopItem.Saved saved) {
    return this.items.computeIfAbsent(saved.id, id -> ShopItem.restore(saved, this));
  }
}
