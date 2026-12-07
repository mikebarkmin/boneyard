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
  void twoCharmsOfATierMergeIntoTheNext() {
    RunState run = RunState.start(BagType.BONE, 8);
    HouseRule sniff = HouseRules.create("sniff");
    run.addRule(sniff);
    assertEquals(4, sniff.state()[0]);
    run.addRule(HouseRules.create("sniff"));
    assertEquals(1, run.rules().size());
    assertEquals(2, sniff.tier());
    assertEquals(8, sniff.state()[0]);
    assertEquals(2 * HouseRules.create("sniff").price(), sniff.price());
    // a tier-I copy next to a tier II: buying another tier I merges twice, into a tier III
    HouseRule second = HouseRules.create("sniff");
    run.addRule(HouseRules.create("snake_eyes"));
    run.addRule(second);
    assertEquals(3, run.rules().size());
    run.addRule(HouseRules.create("sniff"));
    assertEquals(2, run.rules().size());
    assertEquals(3, sniff.tier());
    assertFalse(run.rules().contains(second));
  }

  @Test
  void aFullRunStillTakesACharmThatMerges() {
    RunState run = RunState.start(BagType.BONE, 8);
    String[] ids = {"sniff", "snake_eyes", "surveyor", "edge_runner", "corner_stone"};
    for (String id : ids) {
      run.addRule(HouseRules.create(id));
    }
    assertFalse(run.hasRuleSlot());
    assertFalse(run.canTakeRule(HouseRules.create("odd_fellow")));
    assertTrue(run.canTakeRule(HouseRules.create("sniff")));
    assertFalse(run.canTakeRule(HouseRules.create("sniff").withTier(2)));
    run.addRule(HouseRules.create("sniff"));
    assertEquals(2, run.rules().get(0).tier());
  }

  @Test
  void charmsStopAtTierFour() {
    RunState run = RunState.start(BagType.BONE, 8);
    run.addRule(HouseRules.create("sniff").withTier(4));
    assertFalse(run.canTakeRule(HouseRules.create("sniff").withTier(4)) && !run.hasRuleSlot());
    assertTrue(run.maxedCharms().contains("sniff"));
    run.addRule(HouseRules.create("sniff").withTier(4));
    assertEquals(2, run.rules().size());
  }

  /** A charm that grows on demand, to test what a merge does with growth. */
  private static final class Grower extends HouseRule {
    Grower() {
      super("grower", boneyard.core.content.Rarity.COMMON);
    }

    void feed(double by) {
      this.grow(by, false);
    }

    double gained() {
      return this.grown();
    }
  }

  @Test
  void aMergeKeepsTheGrowthOfBoth() {
    RunState run = RunState.start(BagType.BONE, 8);
    Grower held = new Grower();
    held.feed(0.5);
    run.addRule(held);
    Grower bought = new Grower();
    bought.feed(0.25);
    run.addRule(bought);
    assertEquals(1, run.rules().size());
    assertEquals(2, held.tier());
    assertEquals(0.75, held.gained(), 1e-9);
  }
}
