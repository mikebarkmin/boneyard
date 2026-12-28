package boneyard.core.model;

import java.util.HashMap;
import java.util.Map;

/**
 * The stones already rebuilt while a save is read: one instance per stone id, so that every
 * reference to a stone (the bag, the hand, the grid, the shop) stays the same object.
 */
public final class StoneCache {

  private final Map<Integer, Stone> byId = new HashMap<>();

  /** @return the stone of this save data, rebuilt once and shared from then on */
  public Stone get(Stone.Saved saved) {
    return this.byId.computeIfAbsent(saved.id, id -> Stone.restore(saved));
  }
}
