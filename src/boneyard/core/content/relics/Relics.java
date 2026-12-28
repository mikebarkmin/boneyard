package boneyard.core.content.relics;

import boneyard.core.content.HouseRule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Boss relics: stronger charms, one for every boss, offered after the boss is beaten. A run holds
 * one relic at a time in its own slot; a new one replaces the old. So every beaten boss asks
 * whether to keep what the build has or take what the boss left behind.
 */
public final class Relics {

  /** boss id: its relic */
  private static final Map<String, Supplier<HouseRule>> BY_BOSS = Map.of(
      "mason", Trowel::new, "accountant", Ledger::new, "matador", Cape::new, "purist", Pearl::new,
      "frost", FrozenHeart::new, "hoarder", Sack::new, "mirror", Shard::new, "gambler", LoadedDie::new,
      "collapse", Keystone::new, "king", Crown::new);

  private static final List<String> ORDER = List.of("mason", "accountant", "matador", "purist", "frost",
      "hoarder", "mirror", "gambler", "collapse", "king");

  private Relics() {}

  /** @return a fresh instance of every relic, in boss order */
  public static List<HouseRule> all() {
    List<HouseRule> result = new ArrayList<>();
    for (String boss : ORDER) {
      result.add(BY_BOSS.get(boss).get());
    }
    return result;
  }

  /** @return the id of the boss a relic belongs to */
  public static String bossOf(String relicId) {
    for (String boss : ORDER) {
      if (BY_BOSS.get(boss).get().id().equals(relicId)) {
        return boss;
      }
    }
    throw new IllegalArgumentException("No relic " + relicId);
  }

  public static HouseRule ofBoss(String bossId) {
    return BY_BOSS.get(bossId).get();
  }

  public static HouseRule create(String id) {
    for (HouseRule r : all()) {
      if (r.id().equals(id)) {
        return r;
      }
    }
    throw new IllegalArgumentException("No relic " + id);
  }

  /**
   * @param bossId the boss just beaten: its own relic is always among the choices
   * @param held the relic held now, or null: it is not offered again
   * @return three relics to choose from
   */
  public static List<HouseRule> choices(String bossId, HouseRule held, Random random) {
    List<HouseRule> result = new ArrayList<>();
    HouseRule own = ofBoss(bossId);
    if (held == null || !held.id().equals(own.id())) {
      result.add(own);
    }
    List<String> others = new ArrayList<>(ORDER);
    others.remove(bossId);
    others.remove("king");          // the crown is the King's alone
    Collections.shuffle(others, random);
    for (String boss : others) {
      HouseRule r = BY_BOSS.get(boss).get();
      if (result.size() < 3 && (held == null || !held.id().equals(r.id()))) {
        result.add(r);
      }
    }
    return result;
  }
}
