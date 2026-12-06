package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.model.Grid;
import boneyard.core.model.Inlay;
import boneyard.core.model.JoinKind;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.core.rules.JoinRules;
import boneyard.core.rules.LegalMoves;
import java.util.List;
import org.junit.jupiter.api.Test;

class LegalMovesTest {

  private static Grid gridWithSet(int a, int b) {
    Grid grid = new Grid(6, 4);
    Stone set = new Stone(0, a, b);
    grid.place(new Placement(set, null, new Pos(2, 1), new Pos(3, 1), a, b, JoinKind.SET), 1);
    return grid;
  }

  private static Placement matching(Grid grid, Stone stone) {
    return LegalMoves.forStone(grid, stone, JoinRules.CLASSIC).stream().filter(p -> p.join() == JoinKind.MATCH)
        .findFirst().orElseThrow();
  }

  @Test
  void firstStoneMayGoAnywhere() {
    Grid grid = new Grid(3, 1);
    List<Placement> moves = LegalMoves.forStone(grid, new Stone(1, 2, 5), JoinRules.CLASSIC);
    // cells (0,1),(1,2) in both directions and both orientations: 2 pairs x 2 directions x 2 orientations
    assertEquals(8, moves.size());
  }

  @Test
  void setHasTwoOpenEnds() {
    Grid grid = gridWithSet(3, 4);
    assertEquals(List.of(3, 4), grid.endValues());
  }

  @Test
  void anyStoneMayJoinButAMismatchIsABrokenJoint() {
    Grid grid = gridWithSet(3, 4);
    List<Placement> moves = LegalMoves.forStone(grid, new Stone(1, 4, 6), JoinRules.CLASSIC);
    assertTrue(moves.stream().anyMatch(p -> p.join() == JoinKind.MATCH));
    assertTrue(moves.stream().allMatch(p -> (p.join() == JoinKind.MATCH) == (p.firstValue() == p.end().value())));
    assertTrue(moves.stream().filter(p -> p.join() != JoinKind.MATCH).allMatch(p -> p.join() == JoinKind.BROKEN));
    // nothing matches 5|6, yet it can still go down: broken
    List<Placement> broken = LegalMoves.forStone(grid, new Stone(2, 5, 6), JoinRules.CLASSIC);
    assertFalse(broken.isEmpty());
    assertTrue(broken.stream().allMatch(p -> p.join() == JoinKind.BROKEN));
  }

  @Test
  void matadorJoinsOnSeven() {
    Grid grid = gridWithSet(3, 4);
    JoinRules matador = new JoinRules(false, true);
    List<Placement> moves = LegalMoves.forStone(grid, new Stone(1, 4, 6), matador);
    assertTrue(moves.stream().anyMatch(p -> p.join() == JoinKind.SEVEN));
    assertTrue(moves.stream().allMatch(p -> (p.join() == JoinKind.SEVEN) == (p.end().value() + p.firstValue() == 7)));
    assertTrue(moves.stream().filter(p -> p.join() != JoinKind.SEVEN).allMatch(p -> p.join() == JoinKind.BROKEN));
  }

  @Test
  void wildStoneJoinsAnything() {
    Grid grid = gridWithSet(3, 4);
    Stone wild = new Stone(1, 0, 0);
    wild.setInlay(Inlay.WILD);
    assertTrue(LegalMoves.forStone(grid, wild, JoinRules.CLASSIC).stream().allMatch(p -> p.join() == JoinKind.WILD));
  }

  @Test
  void placingMovesTheEndAndUndoRestoresIt() {
    Grid grid = gridWithSet(3, 4);
    Placement move = matching(grid, new Stone(1, 4, 6));
    grid.place(move, 1);
    assertEquals(List.of(3, 6), grid.endValues().stream().sorted().toList());
    grid.undo();
    assertEquals(List.of(3, 4), grid.endValues().stream().sorted().toList());
  }

  @Test
  void doubleOpensABranch() {
    Grid grid = gridWithSet(3, 4);
    Placement move = matching(grid, new Stone(1, 4, 4));
    grid.place(move, 1);
    assertEquals(3, grid.ends().size());
  }

  @Test
  void wallsBlock() {
    Grid grid = Grid.fromTemplate("#..#");
    assertEquals(4, LegalMoves.forStone(grid, new Stone(1, 1, 2), JoinRules.CLASSIC).size());
  }

  @Test
  void aGhostPipLetsAHalfCountTwoNumbers() {
    Stone stone = new Stone(50, 3, 5);
    stone.addGhostPip();
    assertEquals(java.util.List.of(3, 4), java.util.Arrays.stream(stone.topValues()).boxed().toList());
    assertEquals(java.util.List.of(5, 6), java.util.Arrays.stream(stone.bottomValues()).boxed().toList());
    Grid grid = Grid.fromTemplate("..");
    var moves = LegalMoves.forStone(grid, stone, JoinRules.CLASSIC);
    assertEquals(4, moves.size()); // two cells to start from and two physical orientations
    assertTrue(moves.stream().allMatch(p -> p.firstValue() + p.secondValue() == 8));
  }

  @Test
  void aGhostHalfJoinsCleanlyWhereItsPrintedNumberWouldBreak() {
    Grid grid = Grid.fromTemplate(boneyard.core.content.Layouts.OPEN);
    grid.place(new Placement(new Stone(1, 4, 4), null, new Pos(2, 1), new Pos(3, 1), 4, 4, JoinKind.SET), 1);
    Stone stone = new Stone(2, 3, 0);
    JoinRules rules = JoinRules.CLASSIC;
    assertTrue(LegalMoves.forStone(grid, stone, rules).stream().noneMatch(p -> !p.join().isBroken()));
    stone.addGhostPip();
    assertTrue(LegalMoves.forStone(grid, stone, rules).stream()
        .anyMatch(p -> p.join() == JoinKind.MATCH && p.firstValue() == 4));
  }

  @Test
  void aGhostEndResolvesWhenAnotherStoneJoinsAndResetsOnUndo() {
    Grid grid = Grid.fromTemplate("....");
    Stone ghost = new Stone(1, 1, 3);
    ghost.addGhostPip();
    Placement set = LegalMoves.forStone(grid, ghost, JoinRules.CLASSIC).get(0);
    var placed = grid.place(set, 1);
    grid.commit();
    assertEquals(3, placed.valueAt(set.second()));

    Placement join = matching(grid, new Stone(2, 4, 6));
    assertEquals(4, join.endValue());
    grid.place(join, 2);
    assertEquals(4, placed.valueAt(set.second()));
    assertEquals(List.of(1, 6), grid.endValues());

    grid.undo();
    assertEquals(3, placed.valueAt(set.second()));
    assertEquals(List.of(1, 3), grid.endValues());
  }

  @Test
  void ghostPipsCanResolveOnBothSidesOfASevenJoint() {
    Grid grid = Grid.fromTemplate("....");
    Stone ghost = new Stone(1, 1, 2);
    ghost.addGhostPip();
    grid.place(LegalMoves.forStone(grid, ghost, JoinRules.CLASSIC).get(0), 1);

    Stone incoming = new Stone(2, 3, 5);
    incoming.addGhostPip();
    var moves = LegalMoves.forStone(grid, incoming, new JoinRules(false, true));
    var joint = moves.stream().filter(p -> p.firstIsTop()).findFirst().orElseThrow();
    assertEquals(JoinKind.SEVEN, joint.join());
    assertEquals(3, joint.endValue());
    assertEquals(4, joint.firstValue());
    assertEquals(5, joint.secondValue());
    assertEquals(1, moves.stream().filter(p -> p.firstIsTop()).count());
  }

  @Test
  void aGhostEndStillRespectsTheRestrictionUnderItsStone() {
    Grid grid = Grid.fromTemplate("dd..");
    Stone ghost = new Stone(1, 2, 2);
    ghost.addGhostPip();
    grid.place(LegalMoves.forStone(grid, ghost, JoinRules.CLASSIC).get(0), 1);
    var moves = LegalMoves.forStone(grid, new Stone(2, 3, 5), JoinRules.CLASSIC);
    assertFalse(moves.isEmpty());
    assertTrue(moves.stream().allMatch(p -> p.join() == JoinKind.BROKEN));
  }

  @Test
  void ghostPipsAutomaticallySatisfyACellRestriction() {
    Grid grid = Grid.fromTemplate("dd");
    Stone ghost = new Stone(1, 1, 2);
    ghost.addGhostPip();
    var moves = LegalMoves.forStone(grid, ghost, JoinRules.CLASSIC);
    assertEquals(4, moves.size());
    assertTrue(moves.stream().allMatch(p -> p.firstValue() == 2 && p.secondValue() == 2));
  }

  @Test
  void halvesHoldAtMostNinePips() {
    Stone stone = new Stone(3, 9, 8);
    assertTrue(stone.addGhostPip());
    assertEquals(0, stone.ghostTop());
    assertEquals(1, stone.ghostBottom());
    assertFalse(stone.addGhostPip());
  }
}
