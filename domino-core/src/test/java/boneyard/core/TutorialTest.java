package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.content.relics.Shard;
import boneyard.core.content.rules.Muggins;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Placement;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.TableState;
import boneyard.core.run.Tutorial;
import boneyard.core.scoring.Pattern;
import org.junit.jupiter.api.Test;

/** The lessons of the tutorial must work out with its hand: a Fives, then a Chain, then the tribute. */
class TutorialTest {

  private static Stone inHand(TableState t, int a, int b) {
    return t.hand().stream().filter(s -> (s.top() == a && s.bottom() == b) || (s.top() == b && s.bottom() == a))
        .findFirst().orElseThrow();
  }

  /** Lays a stone with {@code value} against the open end showing {@code value}, without breaking a joint. */
  private static PlacedStone layOn(TableState t, Stone stone, int value, PlacedStone owner) {
    Placement p = t.legalMoves(stone).stream()
        .filter(m -> !m.join().isBroken() && m.firstValue() == value && m.end() != null && m.end().value() == value
            && (owner == null || m.end().owner() == owner))
        .findFirst().orElseThrow(() -> new AssertionError("cannot lay " + stone + " on a " + value));
    return t.stage(p);
  }

  @Test
  void theLessonsWorkOut() {
    RunState run = Tutorial.run();
    TableState t = Tutorial.table(run);
    assertEquals(1, t.grid().placed().size());
    assertEquals(7, t.hand().size());
    // lesson 1: the 5|2 on the 5 makes the ends 3 + 2 = 5
    layOn(t, inHand(t, 5, 2), 5, null);
    assertTrue(t.preview().triggered().contains(Pattern.FIVES), "Fives, scores " + t.preview().triggered());
    t.play();
    // lesson 2: a Chain on the 3
    PlacedStone a = layOn(t, inHand(t, 3, 1), 3, null);
    PlacedStone b = layOn(t, inHand(t, 1, 4), 1, a);
    layOn(t, inHand(t, 4, 0), 4, b);
    assertTrue(t.preview().triggered().contains(Pattern.CHAIN), "Chain, scores " + t.preview().triggered());
    t.play();
    assertTrue(t.isWon(), "two guided plays reach the tribute: " + t.score() + " of " + t.target());
  }

  @Test
  void mirrorShardAddsToMugginsOnConsecutiveFives() {
    RunState run = Tutorial.run();
    run.addRule(new Muggins());
    run.setRelic(new Shard());
    TableState table = Tutorial.table(run);

    layOn(table, inHand(table, 5, 2), 5, null);
    assertEquals(2, table.play().steps().stream()
        .filter(step -> step.source().equals("pattern.FIVES") && step.multAdd() > 0).count());

    PlacedStone first = layOn(table, inHand(table, 3, 1), 3, null);
    layOn(table, inHand(table, 1, 4), 1, first);
    layOn(table, inHand(table, 2, 6), 2, null);
    assertEquals(4, table.preview().steps().stream()
        .filter(step -> step.source().equals("pattern.FIVES") && step.multAdd() > 0).count());
  }
}
