package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.model.Grid;
import boneyard.core.model.JoinKind;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.PatternDetector;
import java.util.List;
import org.junit.jupiter.api.Test;

class PatternTest {

  private static Grid set(int a, int b) {
    Grid grid = new Grid(8, 8);
    grid.place(new Placement(new Stone(0, a, b), null, new Pos(3, 3), new Pos(4, 3), a, b, JoinKind.SET), 1);
    return grid;
  }

  @Test
  void fivesOnMultiplesOfFive() {
    assertTrue(PatternDetector.detect(set(2, 3), List.of(), false, false).contains(Pattern.FIVES));
    assertTrue(!PatternDetector.detect(set(2, 2), List.of(), false, false).contains(Pattern.FIVES));
    assertTrue(PatternDetector.detect(set(2, 4), List.of(), true, false).contains(Pattern.FIVES));
  }

  /** Adds a stone at (5,3)-(6,3) that attaches to the set's right end, (4,3). */
  private static Grid attach(Grid grid, int near, int far) {
    var end = grid.ends().stream().filter(e -> e.pos().equals(new Pos(4, 3))).findFirst().orElseThrow();
    grid.place(new Placement(new Stone(1, near, far), end, new Pos(5, 3), new Pos(6, 3), near, far, JoinKind.MATCH),
        1);
    return grid;
  }

  @Test
  void aLoneDoubleIsNoBergen() {
    // its two ends always match: that alone must not score
    List<Pattern> found = PatternDetector.detect(set(5, 5), List.of(), false, false);
    assertTrue(!found.contains(Pattern.DOUBLE_BERGEN) && !found.contains(Pattern.BERGEN));
    assertTrue(found.contains(Pattern.FIVES));
    assertTrue(!PatternDetector.detect(set(0, 0), List.of(), false, false).contains(Pattern.BLANK_WALL));
  }

  @Test
  void doubleBergenNeedsTwoStones() {
    // 5|5 set, then 5|5 attached: ends 5 (from the first double) and 5 (the new double)
    List<Pattern> found = PatternDetector.detect(attach(set(5, 5), 5, 5), List.of(), false, false);
    assertTrue(found.contains(Pattern.LOCK) || found.contains(Pattern.DOUBLE_BERGEN), found.toString());
    // 3|4 set, then 4|3 attached: ends 3 and 3 from two stones, no double
    assertTrue(PatternDetector.detect(attach(set(3, 4), 4, 3), List.of(), false, false).contains(Pattern.BERGEN));
  }

  @Test
  void blankWall() {
    assertTrue(PatternDetector.detect(attach(set(0, 2), 2, 0), List.of(), false, false).contains(Pattern.BLANK_WALL));
  }

  @Test
  void fivesScalesWithSumAndLevel() {
    assertEquals(30, Pattern.FIVES.points(1, 15));
    assertEquals(45, Pattern.FIVES.points(2, 15));
    assertEquals(4, Pattern.FIVES.mult(2));
  }
}
