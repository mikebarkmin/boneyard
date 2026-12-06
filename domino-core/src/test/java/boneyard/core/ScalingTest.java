package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.content.BagType;
import boneyard.core.content.HouseRules;
import boneyard.core.content.HouseRule;
import boneyard.core.run.RunState;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableState;
import org.junit.jupiter.api.Test;

/** The score curve, endless mode and the charms that grow during a run. */
class ScalingTest {

  /** Wins the next table without playing it. */
  private static TableState winNext(RunState run) {
    TableState table = run.startTable(run.offers().get(0));
    table.debugWin();
    assertTrue(run.finishTable(table).won());
    run.advance();
    return table;
  }

  @Test
  void scoreLinesGrowFasterAndFasterInEndlessMode() {
    double previousStep = 0;
    for (int hall = 2; hall <= 20; hall++) {
      double step = RunState.hallTarget(hall) / RunState.hallTarget(hall - 1);
      assertTrue(step > 1, "crypt " + hall);
      if (hall > RunState.HALLS + 1) {
        assertTrue(step > previousStep, "the step grows in endless mode, crypt " + hall);
      }
      previousStep = step;
    }
  }

  @Test
  void afterTheKingTheRunCanGoOnForever() {
    RunState run = RunState.start(BagType.BONE, 5);
    for (int i = 0; i < RunState.HALLS * 3; i++) {
      winNext(run);
    }
    assertTrue(run.isOver());
    assertTrue(run.isWon());
    run.continueEndless();
    assertTrue(run.isEndless());
    assertFalse(run.isOver());
    run.openShop();
    run.advance();
    assertEquals(RunState.HALLS + 1, run.hall());
    assertEquals(TableKind.FIRST, run.step());
    for (int i = 0; i < 3 * 3; i++) {
      TableState table = winNext(run);
      assertNotNull(table.offer());
      assertTrue(table.target() > 0);
    }
    assertEquals(RunState.HALLS + 4, run.hall());
    assertFalse(run.isOver());
    assertTrue(run.isWon(), "an endless run stays won");
  }

  @Test
  void growingCharmsGrowWithTheRun() {
    RunState run = RunState.start(BagType.BONE, 8);
    HouseRule tally = HouseRules.create("tally_marks");
    HouseRule ossuary = HouseRules.create("ossuary");
    run.addRule(tally);
    run.addRule(ossuary);
    for (int i = 0; i < 3; i++) {
      winNext(run);
    }
    assertEquals(3, tally.state()[0]);
    assertEquals(1.5, ossuary.state()[0]);
  }
}
