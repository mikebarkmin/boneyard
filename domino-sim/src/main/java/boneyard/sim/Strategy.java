package boneyard.sim;

import boneyard.core.model.Inlay;
import boneyard.core.scoring.Pattern;
import java.util.List;
import java.util.Set;

/**
 * A plan for a run, the way a player commits to a build: the charms it wants, the patterns it
 * levels and the enchantments it puts on its stones. The {@link Bot} plays every plot the same way
 * (it always picks the best scoring play); a strategy only changes what it buys from Ossa. Running
 * every strategy tells whether several builds can win, which is what gives the game replay value.
 *
 * @param charms the house rules this build is made of, bought first and kept
 * @param sheets the patterns it levels with flash sheets
 * @param enchants the inlays it puts on its stones
 */
public record Strategy(String name, List<String> charms, Set<Pattern> sheets, Set<Inlay> enchants) {

  /** @return the charm the build is built around: the first of its list */
  public String keyCharm() {
    return this.charms.get(0);
  }

  /** Fives: steer the ends to multiples of 5 and level it hard. */
  public static final Strategy FIVES = new Strategy("fives",
      List.of("muggins", "all_threes", "hungry_grave", "even_keel", "lucky_seven", "tally_marks"),
      Set.of(Pattern.FIVES), Set.of(Inlay.LUCKY, Inlay.EMBER, Inlay.GOLD));

  /** Bergen and Lock: pairs of equal ends, doubles. */
  public static final Strategy BERGEN = new Strategy("bergen",
      List.of("mourners", "sniff", "double_trouble", "snake_eyes", "grave_choir", "heavy_hand"),
      Set.of(Pattern.BERGEN, Pattern.DOUBLE_BERGEN, Pattern.LOCK), Set.of(Inlay.LUCKY, Inlay.GOLD, Inlay.IRON));

  /** Long lines: more stones per play, chains, spinners, corners and edges. */
  public static final Strategy CHAIN = new Strategy("chain",
      List.of("funeral_procession", "long_arm", "domino_effect", "corner_stone", "edge_runner", "heavy_hand"),
      Set.of(Pattern.CHAIN, Pattern.SPINNER), Set.of(Inlay.EMBER, Inlay.LUCKY));

  /** x Mult: whatever multiplies, the growing charms first. */
  public static final Strategy XMULT = new Strategy("xmult",
      List.of("grave_choir", "ossuary", "clockwork", "last_call", "lucky_seven", "double_trouble"),
      Set.of(Pattern.FIVES, Pattern.BERGEN), Set.of(Inlay.ROTTEN, Inlay.LUCKY));

  /** Matador: joints that sum to 7. */
  public static final Strategy MATADOR = new Strategy("matador",
      List.of("seventh_seal", "matador_code", "sniff", "high_roller", "odd_fellow", "domino_effect"),
      Set.of(Pattern.MATADOR, Pattern.CHAIN), Set.of(Inlay.LUCKY, Inlay.EMBER));

  /** The stones themselves: enchant as many as possible, pip charms. */
  public static final Strategy STONES = new Strategy("stones",
      List.of("reliquary", "boneyard_rat", "high_roller", "odd_fellow", "tally_marks", "sniff"),
      Set.of(Pattern.FIVES), Set.of(Inlay.LUCKY, Inlay.EMBER, Inlay.GOLD, Inlay.IRON));

  /** Spinner: many open ends, doubles open more (the Ghost bag starts with Spinner at level 3). */
  public static final Strategy SPINNER = new Strategy("spinner",
      List.of("crossroads", "paupers_grave", "sniff", "double_trouble", "corner_stone", "edge_runner"),
      Set.of(Pattern.SPINNER, Pattern.FIVES), Set.of(Inlay.LUCKY, Inlay.EMBER));

  /** Plain stones: never enchants, grows with every plain stone placed. */
  public static final Strategy PLAIN = new Strategy("plain",
      List.of("bare_bones", "domino_effect", "tally_marks", "high_roller", "odd_fellow", "long_arm"),
      Set.of(Pattern.FIVES, Pattern.CHAIN), Set.of());

  public static final List<Strategy> ALL = List.of(FIVES, BERGEN, CHAIN, XMULT, MATADOR, STONES, SPINNER, PLAIN);
}
