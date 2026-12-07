package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.content.BagType;
import boneyard.core.content.Boss;
import boneyard.core.content.Bosses;
import boneyard.core.content.Layouts;
import boneyard.core.content.TableModifier;
import boneyard.core.model.CellType;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableOffer;
import boneyard.core.run.TableState;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The boss fight: seals, telegraphed moves and the rage. */
class BossFightTest {

  private static TableState bossTable(String boss, long seed, long target) {
    RunState run = RunState.start(BagType.BONE, seed);
    return run.startTable(new TableOffer(TableKind.BOSS, TableModifier.PLAIN, Bosses.create(boss), Layouts.OPEN,
        target, 5));
  }

  /** The first placement of any stone in the hand that covers the cell, or null. */
  private static Placement covering(TableState table, Pos cell) {
    for (Stone s : table.hand()) {
      for (Placement p : table.legalMoves(s)) {
        if (p.first().equals(cell) || p.second().equals(cell)) {
          return p;
        }
      }
    }
    return null;
  }

  /** The placement closest to an unbroken seal (on one, best). */
  private static Placement towardSeal(TableState table) {
    Placement best = null;
    int bestDistance = Integer.MAX_VALUE;
    for (Stone s : table.hand()) {
      for (Placement p : table.legalMoves(s)) {
        for (Pos seal : table.boss().seals()) {
          for (Pos cell : List.of(p.first(), p.second())) {
            int d = Math.abs(cell.x() - seal.x()) + Math.abs(cell.y() - seal.y());
            if (d < bestDistance) {
              bestDistance = d;
              best = p;
            }
          }
        }
      }
    }
    return best;
  }

  /** The first placement that touches neither a seal nor a threatened cell. */
  private static Placement clear(TableState table) {
    Boss boss = table.boss();
    for (Stone s : table.hand()) {
      for (Placement p : table.legalMoves(s)) {
        if (!boss.seals().contains(p.first()) && !boss.seals().contains(p.second())
            && !boss.threat().contains(p.first()) && !boss.threat().contains(p.second())) {
          return p;
        }
      }
    }
    return null;
  }

  @Test
  void aBossTableStartsWithThreeSealsAndAPlannedMove() {
    for (long seed = 1; seed <= 20; seed++) {
      Boss boss = bossTable("mason", seed, 100_000).boss();
      assertEquals(Boss.SEALS, new HashSet<>(boss.seals()).size());
      assertEquals(2, boss.threat().size());
      assertTrue(boss.threat().stream().noneMatch(boss.seals()::contains));
    }
  }

  @Test
  void theMasonWallsTheCellsHeThreatened() {
    TableState table = bossTable("mason", 3, 100_000);
    Placement p = clear(table);
    table.stage(p);
    List<Pos> threat = List.copyOf(table.boss().threat());
    table.play();
    for (Pos cell : threat) {
      assertEquals(CellType.WALL, table.grid().cell(cell).type(), "threatened " + cell);
    }
    assertEquals(threat.size(), table.boss().lastTurn().changed().size());
  }

  @Test
  void aStoneOnASealBreaksItAndTheBossSkipsItsMove() {
    TableState table = bossTable("mason", 5, 100_000);
    Boss boss = table.boss();
    Pos seal = boss.seals().get(0);
    List<Pos> threat = List.copyOf(boss.threat());
    table.stage(covering(table, seal));
    table.play();
    assertEquals(1, boss.sealsBroken());
    assertEquals(Boss.SEAL_SOULS, boss.lastTurn().souls());
    assertFalse(boss.seals().contains(seal));
    assertTrue(boss.lastTurn().skipped());
    assertTrue(boss.lastTurn().changed().isEmpty());
    for (Pos cell : threat) {
      assertTrue(table.grid().cell(cell).type() != CellType.WALL || table.grid().cell(cell).occupant() != null);
    }
  }

  @Test
  void breakingEverySealLiftsTheBossRuleAndPays() {
    // the Hoarder takes a stone from the hand; beaten, it gives it back
    for (long seed = 1; seed <= 40; seed++) {
      RunState run = RunState.start(BagType.BONE, seed);
      run.setRelic(boneyard.core.content.relics.Relics.create("frozen_heart"));
      TableState table = run.startTable(new TableOffer(TableKind.BOSS, TableModifier.PLAIN, Bosses.create("hoarder"),
          Layouts.OPEN, Long.MAX_VALUE / 4, 5));
      Boss boss = table.boss();
      int hand = table.handSize();
      int souls = run.souls();
      while (!table.isOver() && !boss.isBroken()) {
        // as many stones as a play takes, each covering a seal or getting closest to one
        for (int k = 0; k < table.maxPerPlay() && table.canStage(); k++) {
          Placement p = towardSeal(table);
          if (p == null) {
            break;
          }
          table.stage(p);
        }
        if (table.pending().isEmpty()) {
          break;
        }
        table.play();
      }
      if (boss.isBroken()) {
        assertEquals(hand + 1, table.handSize());
        // a soul for each seal, and the relic a tier up
        assertTrue(run.souls() >= souls + Boss.SEALS * Boss.SEAL_SOULS, "souls " + souls + " -> " + run.souls());
        assertEquals(2, run.relic().tier());
        assertTrue(boss.lastTurn().relicUp());
        assertFalse(table.effects().contains(boss));
        assertTrue(boss.threat().isEmpty());
        return;
      }
    }
    throw new AssertionError("no seed let the test break every seal");
  }

  @Test
  void theFirstLineEmptiesTheScoreAndTheBossRagesWithFreshSeals() {
    // a line of 1: the first play reaches it, the second beats the boss
    TableState table = bossTable("purist", 7, 1);
    Boss boss = table.boss();
    int plays = table.playsLeft();
    table.stage(clear(table));
    table.play();
    assertEquals(2, table.phase());
    assertEquals(plays, table.playsLeft(), "the second half gives the play back");
    assertEquals(0, table.score());
    assertFalse(table.isOver());
    assertTrue(boss.isEnraged());
    assertTrue(boss.lastTurn().enraged());
    assertEquals(4, boss.nextMoveSize());
    // no seal was broken: the three are still there, and one more joins them
    assertEquals(Boss.SEALS + Boss.NEW_STAGE_SEALS, boss.seals().size());
    assertEquals(boss.seals().size(), new HashSet<>(boss.seals()).size());
    playOut(table);
    assertTrue(table.isWon());
    assertEquals(2, table.phase());
  }

  /** Plays any legal stone until the table is over. */
  private static void playOut(TableState table) {
    while (!table.isOver()) {
      Placement p = table.hand().stream().flatMap(st -> table.legalMoves(st).stream()).findFirst().orElse(null);
      if (p == null) {
        table.pass();
      } else {
        table.stage(p);
        table.play();
      }
    }
  }

  @Test
  void theKingTakesHisTributeThreeTimesAndSwitchesOffTwoPatternsAtTheEnd() {
    TableState table = bossTable("king", 11, 1);
    boneyard.core.content.bosses.BoneyardKing king = (boneyard.core.content.bosses.BoneyardKing) table.boss();
    assertEquals(3, king.lines());
    int plays = table.playsLeft();
    while (!table.isOver() && table.phase() < 3) {
      Placement p = table.hand().stream().flatMap(st -> table.legalMoves(st).stream()).findFirst().orElseThrow();
      table.stage(p);
      table.play();
      assertTrue(king.twists().size() == 1 || table.phase() == 3, "two patterns only in stage 3");
    }
    assertEquals(3, table.phase());
    assertFalse(table.isWon());
    assertEquals(2, king.twists().size());
    assertFalse(king.twists().get(0) == king.twists().get(1));
    assertTrue(table.playsLeft() >= plays - 2, "each new stage gives a play back");
  }

  @Test
  void anOrdinaryTableHasOneLine() {
    RunState run = RunState.start(BagType.BONE, 3);
    TableState table = run.startTable(new TableOffer(TableKind.FIRST, TableModifier.PLAIN, null, Layouts.OPEN, 1, 3));
    playOut(table);
    assertTrue(table.isWon());
    assertEquals(1, table.phase());
  }

  @Test
  void aMoveNeverLeavesTheHandWithoutAPlace() {
    for (String id : List.of("mason", "collapse", "matador", "purist")) {
      for (long seed = 1; seed <= 15; seed++) {
        TableState table = bossTable(id, seed, Long.MAX_VALUE / 4);
        while (!table.isOver()) {
          Placement p = clear(table);
          if (p == null) {
            p = table.hand().stream().flatMap(s -> table.legalMoves(s).stream()).findFirst().orElse(null);
          }
          if (p == null) {
            table.pass();
            continue;
          }
          table.stage(p);
          table.play();
          if (!table.boss().lastTurn().changed().isEmpty()) {
            assertFalse(table.isBlocked(), id + " blocked the table, seed " + seed);
          }
        }
      }
    }
  }
}
