package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.content.BagType;
import boneyard.core.scoring.Pattern;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Placement;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.Shop;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreResult;
import org.junit.jupiter.api.Test;
import java.util.List;

class RunTest {

  @Test
  void newRunHas28Stones() {
    RunState run = RunState.start(BagType.BONE, 1);
    assertEquals(28, run.bag().size());
    assertEquals(2, run.offers().size());
  }

  @Test
  void tableDealsAHandAndScoresAPlay() {
    RunState run = RunState.start(BagType.BONE, 42);
    TableState table = run.startTable(run.offers().get(0));
    assertEquals(7, table.hand().size());
    Stone stone = table.hand().get(0);
    Placement move = table.legalMoves(stone).get(0);
    table.stage(move);
    assertEquals(6, table.hand().size());
    ScoreResult result = table.play();
    assertTrue(result.total() > 0);
    assertEquals(7, table.hand().size());
    assertEquals(3, table.playsLeft());
    assertFalse(result.steps().isEmpty());
  }

  @Test
  void threeStonesInALineScoreChain() {
    // the first plot: stage one stone, then twice a stone that attaches to the one just staged
    for (long seed = 1; seed < 40; seed++) {
      RunState run = RunState.start(BagType.BONE, seed);
      TableState table = run.startTable(run.offers().get(0));
      table.stage(table.legalMoves(table.hand().get(0)).get(0));
      boolean line = true;
      for (int k = 0; k < 2 && line; k++) {
        PlacedStone last = table.pending().get(table.pending().size() - 1);
        Placement next = table.hand().stream().flatMap(st -> table.legalMoves(st).stream())
            .filter(p -> p.end() != null && p.end().owner() == last).findFirst().orElse(null);
        line = next != null && table.stage(next) != null;
      }
      if (line) {
        assertTrue(table.preview().triggered().contains(Pattern.CHAIN), "a line of three is a Chain, seed " + seed);
        return;
      }
    }
    throw new AssertionError("no seed gave a line of three");
  }

  @Test
  void pickingUpAStagedStoneLiftsWhatHungOnIt() {
    for (long seed = 1; seed < 40; seed++) {
      RunState run = RunState.start(BagType.BONE, seed);
      TableState table = run.startTable(run.offers().get(0));
      table.stage(table.legalMoves(table.hand().get(0)).get(0));
      PlacedStone first = table.pending().get(0);
      Placement onFirst = table.hand().stream().flatMap(st -> table.legalMoves(st).stream())
          .filter(p -> p.end() != null && p.end().owner() == first).findFirst().orElse(null);
      if (onFirst == null) {
        continue;
      }
      PlacedStone second = table.stage(onFirst);
      int hand = table.hand().size();
      // the second hangs on the first: lifting the first lifts both
      assertEquals(List.of(first.stone(), second.stone()), table.pickUp(first));
      assertTrue(table.pending().isEmpty());
      assertEquals(hand + 2, table.hand().size());
      assertTrue(table.grid().isEmpty());
      // lifting the last one leaves the rest
      table.stage(table.legalMoves(first.stone()).get(0));
      PlacedStone again = table.pending().get(0);
      Placement next = table.hand().stream().flatMap(st -> table.legalMoves(st).stream())
          .filter(p -> p.end() != null && p.end().owner() == again).findFirst().orElseThrow();
      PlacedStone last = table.stage(next);
      assertEquals(List.of(last.stone()), table.pickUp(last));
      assertEquals(List.of(again), table.pending());
      return;
    }
    throw new AssertionError("no seed gave two joined stones");
  }

  @Test
  void aBrokenJointHalvesTheMult() {
    RunState run = RunState.start(BagType.BONE, 42);
    TableState table = run.startTable(run.offers().get(0));
    table.stage(table.legalMoves(table.hand().get(0)).get(0));
    table.play();
    Placement broken = table.hand().stream().flatMap(s -> table.legalMoves(s).stream())
        .filter(p -> p.join() == boneyard.core.model.JoinKind.BROKEN).findFirst().orElseThrow();
    table.stage(broken);
    ScoreResult result = table.preview();
    assertTrue(result.steps().stream().anyMatch(s -> s.source().equals("joint.BROKEN") && s.multTimes() == 0.5));
    assertEquals(result.steps().get(result.steps().size() - 1).source(), "joint.BROKEN", "mistakes come last");
  }

  @Test
  void unstageReturnsTheStone() {
    RunState run = RunState.start(BagType.BONE, 7);
    TableState table = run.startTable(run.offers().get(0));
    Stone stone = table.hand().get(0);
    table.stage(table.legalMoves(stone).get(0));
    table.unstage();
    assertTrue(table.hand().contains(stone));
    assertTrue(table.grid().isEmpty());
  }

  @Test
  void buryingHandStonesKeepsTheStagedPlay() {
    RunState run = RunState.start(BagType.BONE, 42);
    TableState table = run.startTable(run.offers().get(0));
    PlacedStone staged = table.stage(table.legalMoves(table.hand().get(0)).get(0));
    Stone buried = table.hand().get(0);
    int handSize = table.hand().size();
    int plays = table.playsLeft();
    int knocks = table.knocksLeft();
    int drawPileSize = table.drawPile().size();

    assertTrue(table.canKnock());
    table.knock(List.of(buried));

    assertEquals(List.of(staged), table.pending());
    assertEquals(List.of(staged), table.grid().placed());
    assertFalse(table.hand().contains(buried));
    assertEquals(handSize, table.hand().size());
    assertEquals(drawPileSize - 1, table.drawPile().size());
    assertEquals(knocks - 1, table.knocksLeft());
    assertEquals(plays, table.playsLeft());
    assertEquals(0, table.score());
    assertTrue(table.play().total() > 0);
  }

  @Test
  void tryingToBuryAStagedStoneLeavesTheHandAndBurialCountIntact() {
    RunState run = RunState.start(BagType.BONE, 42);
    TableState table = run.startTable(run.offers().get(0));
    PlacedStone staged = table.stage(table.legalMoves(table.hand().get(0)).get(0));
    List<Stone> hand = List.copyOf(table.hand());
    int knocks = table.knocksLeft();

    assertThrows(IllegalArgumentException.class, () -> table.knock(List.of(hand.get(0), staged.stone())));

    assertEquals(List.of(staged), table.pending());
    assertEquals(hand, table.hand());
    assertEquals(knocks, table.knocksLeft());
  }

  @Test
  void sameSeedSameRun() {
    RunState a = RunState.start(BagType.BONE, 99);
    RunState b = RunState.start(BagType.BONE, 99);
    TableState ta = a.startTable(a.offers().get(0));
    TableState tb = b.startTable(b.offers().get(0));
    assertEquals(ta.hand().toString(), tb.hand().toString());
  }

  @Test
  void everyBagStarts() {
    for (BagType type : BagType.values()) {
      RunState run = RunState.start(type, 3);
      TableState table = run.startTable(run.offers().get(0));
      assertFalse(table.hand().isEmpty(), type.name());
    }
  }

  @Test
  void shopSellsThings() {
    RunState run = RunState.start(BagType.BONE, 5);
    run.addSouls(50);
    Shop shop = run.openShop();
    int before = shop.items().size();
    assertTrue(shop.buy(shop.items().get(0)));
    assertEquals(before - 1, shop.items().size());
    assertTrue(shop.reroll());
    int size = run.bag().size();
    assertTrue(shop.removeStone(run.bag().get(0)));
    assertEquals(size - 1, run.bag().size());
  }
}
