package boneyard.core.content;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Content that a new player does not meet yet: some charms, tools, bosses and bags only appear
 * once an achievement was earned. The first runs stay simpler, and later runs keep finding new
 * things. The core only knows which id waits for which achievement; the game's profile knows
 * which achievements were earned and hands the rest to {@link boneyard.core.run.RunState} as the
 * locked set.
 *
 * <p>Ids are prefixed by kind, as in {@code rule:hungry_grave}, {@code tool:needle},
 * {@code boss:mirror}, {@code bag:charnel}.
 */
public final class Unlocks {

  /** content id: the achievement that unlocks it. Ordered for the collection screen. */
  private static final Map<String, String> NEEDS = new LinkedHashMap<>();

  static {
    // the growing charms of the builds: earned by playing the build once
    NEEDS.put("rule:ossuary", "first_boss");
    NEEDS.put("rule:hungry_grave", "fives_streak");
    NEEDS.put("rule:mourners", "lock");
    NEEDS.put("rule:funeral_procession", "chain");
    NEEDS.put("rule:seventh_seal", "matador");
    NEEDS.put("rule:reliquary", "enchanted_5");
    NEEDS.put("rule:crossroads", "spinner");
    NEEDS.put("rule:paupers_grave", "domino");
    NEEDS.put("rule:bare_bones", "clean_boss");
    NEEDS.put("rule:grave_choir", "big_play");
    // tools
    NEEDS.put("tool:needle", "rich");
    NEEDS.put("tool:mould", "blank_wall");
    // bosses: two of them only dig themselves out later
    NEEDS.put("boss:mirror", "hall_4");
    NEEDS.put("boss:collapse", "run_won");
    // the later bags
    NEEDS.put("bag:charnel", "run_won");
    NEEDS.put("bag:jet", "thin_bag");
    NEEDS.put("bag:ash", "huge_play");
  }

  private Unlocks() {}

  /** @return the achievement that unlocks this content, or null if it is there from the start */
  public static String needs(String contentId) {
    return NEEDS.get(contentId);
  }

  /** @return every content id that waits for an achievement */
  public static Set<String> all() {
    return NEEDS.keySet();
  }

  /** @return the content ids still locked, given the achievements earned */
  public static Set<String> locked(Set<String> achievements) {
    Set<String> result = new TreeSet<>();
    NEEDS.forEach((id, ach) -> {
      if (!achievements.contains(ach)) {
        result.add(id);
      }
    });
    return result;
  }

  /** @return the content ids an achievement unlocks */
  public static Set<String> unlockedBy(String achievement) {
    Set<String> result = new TreeSet<>();
    NEEDS.forEach((id, ach) -> {
      if (ach.equals(achievement)) {
        result.add(id);
      }
    });
    return result;
  }
}
