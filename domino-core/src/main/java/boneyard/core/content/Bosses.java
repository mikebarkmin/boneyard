package boneyard.core.content;

import boneyard.core.content.bosses.Accountant;
import boneyard.core.content.bosses.BoneyardKing;
import boneyard.core.content.bosses.Collapse;
import boneyard.core.content.bosses.Frost;
import boneyard.core.content.bosses.Gambler;
import boneyard.core.content.bosses.Hoarder;
import boneyard.core.content.bosses.Mason;
import boneyard.core.content.bosses.Matador;
import boneyard.core.content.bosses.Mirror;
import boneyard.core.content.bosses.Purist;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** All bosses, and the order in which a run meets them. */
public final class Bosses {

  private Bosses() {}

  /** @return one instance of every boss except the final one */
  public static List<Boss> regular() {
    return new ArrayList<>(List.of(new Mason(), new Accountant(), new Matador(), new Purist(), new Frost(),
        new Hoarder(), new Mirror(), new Gambler(), new Collapse()));
  }

  /**
   * @param halls the number of halls in a run
   * @return a boss per hall: random regular bosses, the Boneyard King last
   */
  public static List<Boss> forRun(Random random, int halls) {
    return forRun(random, halls, java.util.Set.of());
  }

  /**
   * @param locked content ids still locked: a boss {@code boss:<id>} in it does not come
   * @return a boss per hall: random regular bosses, the Boneyard King last
   */
  public static List<Boss> forRun(Random random, int halls, java.util.Set<String> locked) {
    List<Boss> pool = regular();
    pool.removeIf(b -> locked.contains("boss:" + b.id()));
    Collections.shuffle(pool, random);
    List<Boss> result = new ArrayList<>(pool.subList(0, halls - 1));
    result.add(new BoneyardKing());
    return result;
  }

  public static Boss create(String id) {
    if (id.equals("king")) {
      return new BoneyardKing();
    }
    for (Boss b : regular()) {
      if (b.id().equals(id)) {
        return b;
      }
    }
    throw new IllegalArgumentException("No boss " + id);
  }
}
