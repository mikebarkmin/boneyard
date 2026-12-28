package boneyard.core.run;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Assigns every shop offer one id per save, so that the same offer keeps its identity through the
 * save: a held offer appears in the run's held offers and on the shop's counter at once.
 */
public final class SaveIds {

  private final Map<ShopItem, Integer> ids = new IdentityHashMap<>();
  private int next;

  /** @return the id of this offer in the save being written */
  public int id(ShopItem item) {
    return this.ids.computeIfAbsent(item, key -> this.next++);
  }
}
