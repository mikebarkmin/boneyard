package boneyard.core.rules;

import boneyard.core.model.Cell;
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
    int[][] orientations = orientations(stone);
    if (grid.isEmpty()) {
      for (Pos first : grid.positions()) {
        for (Dir d : Dir.values()) {
          Pos second = first.step(d);
          for (int[] o : orientations) {
            if (fits(grid, stone, first, second, o)) {
              result.add(new Placement(stone, null, first, second, o[0], o[1], JoinKind.SET));
            }
          }
        }
      }
      return result;
    }
    for (OpenEnd end : grid.ends()) {
      for (int[] o : orientations) {
        JoinKind join = join(end.value(), o[0], stone, rules);
        for (Dir d1 : Dir.values()) {
          Pos first = end.pos().step(d1);
          for (Dir d2 : Dir.values()) {
            Pos second = first.step(d2);
            if (!second.equals(end.pos()) && fits(grid, stone, first, second, o)) {
              result.add(new Placement(stone, end, first, second, o[0], o[1], join));
            }
          }
        }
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

  /**
   * @return every way the stone can lie, as {first half, second half}: both ends first, and with
   *     ghost pips every number each half may count
   */
  public static int[][] orientations(Stone stone) {
    java.util.LinkedHashSet<List<Integer>> seen = new java.util.LinkedHashSet<>();
    for (int t : stone.topValues()) {
      for (int b : stone.bottomValues()) {
        seen.add(List.of(t, b));
        seen.add(List.of(b, t));
      }
    }
    int[][] result = new int[seen.size()][];
    int i = 0;
    for (List<Integer> o : seen) {
      result[i++] = new int[] {o.get(0), o.get(1)};
    }
    return result;
  }

  private static boolean fits(Grid grid, Stone stone, Pos first, Pos second, int[] values) {
    return grid.isFree(first) && grid.isFree(second) && accepts(grid.cell(first), stone, values)
        && accepts(grid.cell(second), stone, values);
  }

  private static boolean accepts(Cell cell, Stone stone, int[] values) {
    return stone.inlay() == Inlay.IRON || cell.restriction().accepts(values[0], values[1]);
  }
}
