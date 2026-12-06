package boneyard.core.rules;

import boneyard.core.model.Dir;
import boneyard.core.model.Grid;
import boneyard.core.model.Inlay;
import boneyard.core.model.JoinKind;
import boneyard.core.model.OpenEnd;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds every place a stone can go.
 *
 * <p>A stone covers two neighbouring free cells. Its first half sits next to an open end and joins
 * it. Any number may join any other: a joint that does not match (same number, or sum 7 under
 * Matador rules, or anything for a wild stone) is {@link JoinKind#BROKEN}, which only costs score.
 * So the player can make mistakes, but is never stuck while there is room next to an end. Its
 * second half may continue straight or turn. The very first stone of a table may go anywhere.
 */
public final class LegalMoves {

  private LegalMoves() {}

  public static List<Placement> forStone(Grid grid, Stone stone, JoinRules rules) {
    List<Placement> result = new ArrayList<>();
    boolean canFlip = stone.top() != stone.bottom() || stone.ghostTop() != stone.ghostBottom();
    if (grid.isEmpty()) {
      for (Pos first : grid.positions()) {
        for (Dir d : Dir.values()) {
          Pos second = first.step(d);
          addPlacement(result, grid, stone, null, first, second, true, rules);
          if (canFlip) {
            addPlacement(result, grid, stone, null, first, second, false, rules);
          }
        }
      }
      return result;
    }
    for (OpenEnd end : grid.ends()) {
      addAttachedPlacements(result, grid, stone, end, true, rules);
      if (canFlip) {
        addAttachedPlacements(result, grid, stone, end, false, rules);
      }
    }
    return result;
  }

  /** @return whether the stone has at least one legal placement */
  public static boolean canPlay(Grid grid, Stone stone, JoinRules rules) {
    return !forStone(grid, stone, rules).isEmpty();
  }

  /** @return how a half showing {@code value} joins an end showing {@code endValue} */
  public static JoinKind join(int endValue, int value, Stone stone, JoinRules rules) {
    if (rules.identical() && endValue == value) {
      return JoinKind.MATCH;
    }
    if (rules.seven() && endValue + value == 7) {
      return JoinKind.SEVEN;
    }
    if (stone.inlay() == Inlay.WILD) {
      return JoinKind.WILD;
    }
    return JoinKind.BROKEN;
  }

  private static void addAttachedPlacements(List<Placement> result, Grid grid, Stone stone, OpenEnd end,
      boolean firstIsTop, JoinRules rules) {
    for (Dir d1 : Dir.values()) {
      Pos first = end.pos().step(d1);
      if (!grid.isFree(first)) {
        continue;
      }
      for (Dir d2 : Dir.values()) {
        addPlacement(result, grid, stone, end, first, first.step(d2), firstIsTop, rules);
      }
    }
  }

  private static void addPlacement(List<Placement> result, Grid grid, Stone stone, OpenEnd end, Pos first,
      Pos second, boolean firstIsTop, JoinRules rules) {
    if (!grid.isFree(first) || !grid.isFree(second)) {
      return;
    }
    int firstPips = firstIsTop ? stone.top() : stone.bottom();
    int secondPips = firstIsTop ? stone.bottom() : stone.top();
    int firstGhosts = firstIsTop ? stone.ghostTop() : stone.ghostBottom();
    int secondGhosts = firstIsTop ? stone.ghostBottom() : stone.ghostTop();
    Placement best = null;
    int fewestPips = Integer.MAX_VALUE;
    for (int a = firstPips; a <= firstPips + firstGhosts; a++) {
      for (int b = secondPips; b <= secondPips + secondGhosts; b++) {
        if (!accepts(grid, stone, first, second, a, b)) {
          continue;
        }
        int endValue = end == null ? 0 : matchingEndValue(grid, end, a, rules);
        JoinKind kind = end == null ? JoinKind.SET : join(endValue, a, stone, rules);
        int pips = a + b + endValue;
        // Prefer a natural joint and use the fewest pips needed for that joint and the cells.
        if (best == null || kind.compareTo(best.join()) < 0 || kind == best.join() && pips < fewestPips) {
          best = new Placement(stone, end, first, second, a, b, kind, firstIsTop, endValue);
          fewestPips = pips;
        }
        // Increasing this free half cannot change the joint, so use its first allowed value.
        break;
      }
    }
    if (best != null) {
      result.add(best);
    }
  }

  private static int matchingEndValue(Grid grid, OpenEnd end, int value, JoinRules rules) {
    if (rules.identical() && canCount(grid, end, value)) {
      return value;
    }
    int complement = 7 - value;
    if (rules.seven() && canCount(grid, end, complement)) {
      return complement;
    }
    return end.value();
  }

  private static boolean canCount(Grid grid, OpenEnd end, int requested) {
    if (requested == end.value()) {
      return true;
    }
    if (requested < end.value() || requested > end.maxValue()) {
      return false;
    }
    var owner = end.owner();
    boolean first = end.pos().equals(owner.first());
    int a = first ? requested : owner.valueAt(owner.first());
    int b = first ? owner.valueAt(owner.second()) : requested;
    return accepts(grid, owner.stone(), owner.first(), owner.second(), a, b);
  }

  private static boolean accepts(Grid grid, Stone stone, Pos first, Pos second, int a, int b) {
    return stone.inlay() == Inlay.IRON
        || grid.cell(first).restriction().accepts(a, b) && grid.cell(second).restriction().accepts(a, b);
  }
}
