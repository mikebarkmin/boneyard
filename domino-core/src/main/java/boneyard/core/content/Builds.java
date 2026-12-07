package boneyard.core.content;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The ways a run can go, as families of charms that work together. Ossa leans towards the family
 * the player has started: a charm that shares a family with one already owned comes up twice as
 * often. So a build, once begun, is more likely to find its missing piece, and a run is shaped by
 * the player's choices more than by luck.
 *
 * <p>The simulator's strategies ({@code domino-sim/Strategy.java}) are built from the same lists.
 */
public final class Builds {

  public static final Map<String, List<String>> FAMILIES = Map.of(
      "fives", List.of("muggins", "all_threes", "hungry_grave", "even_keel", "lucky_seven", "tally_marks"),
      "bergen", List.of("mourners", "sniff", "double_trouble", "snake_eyes", "grave_choir", "heavy_hand",
          "mourning_bell"),
      "chain", List.of("funeral_procession", "long_arm", "domino_effect", "corner_stone", "edge_runner",
          "heavy_hand", "forked_path"),
      "xmult", List.of("grave_choir", "ossuary", "clockwork", "last_call", "lucky_seven", "double_trouble"),
      "matador", List.of("seventh_seal", "matador_code", "sniff", "high_roller", "odd_fellow", "domino_effect"),
      "stones", List.of("reliquary", "boneyard_rat", "high_roller", "odd_fellow", "tally_marks", "sniff"),
      "spinner", List.of("crossroads", "paupers_grave", "sniff", "double_trouble", "corner_stone", "edge_runner",
          "forked_path", "mourning_bell"),
      "plain", List.of("bare_bones", "domino_effect", "tally_marks", "high_roller", "odd_fellow", "long_arm"),
      "blank", List.of("blank_sigil", "snake_eyes", "mourning_bell", "mourners"),
      "burial", List.of("grave_sifter", "boneyard_rat", "paupers_grave"));

  private Builds() {}

  /** @return the charms that share a family with any of the given charms (those included) */
  public static Set<String> related(Set<String> owned) {
    Set<String> result = new HashSet<>();
    for (List<String> family : FAMILIES.values()) {
      if (family.stream().anyMatch(owned::contains)) {
        result.addAll(family);
      }
    }
    return result;
  }
}
