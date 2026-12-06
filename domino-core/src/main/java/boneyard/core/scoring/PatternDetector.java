package boneyard.core.scoring;

import boneyard.core.model.Grid;
import boneyard.core.model.JoinKind;
import boneyard.core.model.OpenEnd;
import boneyard.core.model.PlacedStone;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Finds which patterns the board shows after a play. Pure functions, easy to unit-test. */
public final class PatternDetector {

  private PatternDetector() {}

  /**
   * @param grid the board after the play
   * @param play the stones placed in this play, in order
   * @param fivesOnThrees whether Fives also triggers on multiples of 3
   * @param handEmpty whether hand and boneyard are both empty after the play
   * @return the patterns that trigger, in scoring order
   */
  public static List<Pattern> detect(Grid grid, List<PlacedStone> play, boolean fivesOnThrees, boolean handEmpty) {
    List<Pattern> result = new ArrayList<>();
    List<OpenEnd> ends = grid.ends();
    int sum = grid.endSum();
    if (sum > 0 && (sum % 5 == 0 || (fivesOnThrees && sum % 3 == 0))) {
      result.add(Pattern.FIVES);
    }
    Pattern bergen = bergenFamily(ends);
    if (bergen != null) {
      result.add(bergen);
    }
    if (isChain(play)) {
      result.add(Pattern.CHAIN);
    }
    if (ends.size() >= 4) {
      result.add(Pattern.SPINNER);
    }
    if (ends.size() >= 2 && sum == 0 && owners(ends, 0) >= 2) {
      result.add(Pattern.BLANK_WALL);
    }
    if (handEmpty && !play.isEmpty()) {
      result.add(Pattern.DOMINO);
    }
    if (sevenJoints(play) > 0) {
      result.add(Pattern.MATADOR);
    }
    return result;
  }

  /**
   * Lock beats Double Bergen beats Bergen: only the best of the three counts. Matching ends must
   * belong to at least two different stones, so a lone double (whose two ends always match) is
   * not a Bergen by itself.
   */
  static Pattern bergenFamily(List<OpenEnd> ends) {
    Map<Integer, Integer> counts = new HashMap<>();
    for (OpenEnd e : ends) {
      counts.merge(e.value(), 1, Integer::sum);
    }
    if (ends.size() >= 3 && counts.size() == 1 && owners(ends, ends.get(0).value()) >= 2) {
      return Pattern.LOCK;
    }
    boolean bergen = false;
    for (Map.Entry<Integer, Integer> entry : counts.entrySet()) {
      if (entry.getValue() >= 2 && owners(ends, entry.getKey()) >= 2) {
        bergen = true;
        for (OpenEnd e : ends) {
          if (e.value() == entry.getKey() && e.fromDouble()) {
            return Pattern.DOUBLE_BERGEN;
          }
        }
      }
    }
    return bergen ? Pattern.BERGEN : null;
  }

  /** @return how many different stones own the open ends showing this value */
  static int owners(List<OpenEnd> ends, int value) {
    java.util.Set<PlacedStone> owners = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    for (OpenEnd e : ends) {
      if (e.value() == value) {
        owners.add(e.owner());
      }
    }
    return owners.size();
  }

  /** Three or more stones, each attached to the one placed just before it. */
  static boolean isChain(List<PlacedStone> play) {
    if (play.size() < 3) {
      return false;
    }
    for (int i = 1; i < play.size(); i++) {
      if (play.get(i).attachedTo() != play.get(i - 1)) {
        return false;
      }
    }
    return true;
  }

  public static int sevenJoints(List<PlacedStone> play) {
    int count = 0;
    for (PlacedStone s : play) {
      if (s.placement().join() == JoinKind.SEVEN) {
        count++;
      }
    }
    return count;
  }
}
