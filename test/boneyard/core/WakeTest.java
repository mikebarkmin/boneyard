package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.content.BagType;
import boneyard.core.content.Boss;
import boneyard.core.content.Layouts;
import boneyard.core.content.TableModifier;
import boneyard.core.content.bosses.Matador;
import boneyard.core.content.bosses.Purist;
import boneyard.core.model.CellType;
import boneyard.core.model.Inlay;
import boneyard.core.model.JoinKind;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.Shop;
import boneyard.core.run.ShopItem.EnchantItem;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableOffer;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreResult;
import boneyard.core.scoring.ScoreStep;
import boneyard.core.scoring.ScoringEngine;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class WakeTest {

  @Test
  void wakesTheEarlierStoneOnceEvenWithTwoJointsAndHauntCells() {
    TableState table = table(null);
    Stone gold = handStone(table, 0, 2, 3, Inlay.GOLD);
    gold.addBonus(2);
    Stone left = handStone(table, 1, 2, 4, Inlay.WAKE);
    Stone right = handStone(table, 2, 3, 5, Inlay.WAKE);
    PlacedStone earlier = set(table, gold, 3, 2, 4, 2);
    table.grid().cell(earlier.first()).setType(CellType.DOUBLE_PIP);
    table.grid().cell(earlier.second()).setType(CellType.ECHO);
    table.play();

    Placement first = move(table, left, earlier, JoinKind.MATCH);
    table.grid().cell(first.first()).setType(CellType.ECHO);
    int soulsBefore = table.run().souls();
    assertEquals(new ScoringEngine.WakePreview(earlier, 7), ScoringEngine.previewWake(table, first));
    assertTrue(table.pending().isEmpty());
    table.stage(first);

    Placement second = move(table, right, earlier, JoinKind.MATCH);
    assertNull(ScoringEngine.previewWake(table, second));
    table.stage(second);
    ScoreResult preview = table.preview();
    assertEquals(List.of(7.0), wakeSteps(preview).stream().map(ScoreStep::points).toList());
    assertEquals(2, preview.souls());
    assertEquals(1, preview.steps().stream().filter(s -> s.source().equals("cell.ECHO")).count());
    assertEquals(soulsBefore, table.run().souls());

    ScoreResult result = table.play();
    assertEquals(preview, result);
    assertEquals(soulsBefore + 2, table.run().souls());
    assertEquals(2, table.lastPlay().size());
  }

  @Test
  void samePlayAndBrokenJointsDoNotWake() {
    TableState table = table(null);
    Stone first = handStone(table, 0, 2, 3, Inlay.NONE);
    Stone wake = handStone(table, 1, 3, 5, Inlay.WAKE);
    PlacedStone placed = set(table, first, 3, 2, 4, 2);
    Placement samePlay = move(table, wake, placed, JoinKind.MATCH);
    assertNull(ScoringEngine.previewWake(table, samePlay));
    table.stage(samePlay);
    assertTrue(wakeSteps(table.preview()).isEmpty());
    table.unstage();
    table.play();

    Placement broken = move(table, wake, placed, JoinKind.BROKEN);
    assertNull(ScoringEngine.previewWake(table, broken));
    table.stage(broken);
    assertTrue(wakeSteps(table.play()).isEmpty());
  }

  @Test
  void matadorJoinWakesTheOldStoneWithoutRecursingThroughItsWakeInlay() {
    TableState table = table(new Matador());
    Stone gold = handStone(table, 0, 2, 3, Inlay.GOLD);
    Stone firstWake = handStone(table, 1, 4, 6, Inlay.WAKE);
    Stone secondWake = handStone(table, 2, 1, 5, Inlay.WAKE);
    PlacedStone root = set(table, gold, 3, 2, 4, 2);
    table.play();
    PlacedStone earlier = table.stage(move(table, firstWake, root, JoinKind.SEVEN));
    assertEquals(2, table.play().souls());

    Placement next = move(table, secondWake, earlier, JoinKind.SEVEN);
    assertEquals(new ScoringEngine.WakePreview(earlier, 10), ScoringEngine.previewWake(table, next));
    table.stage(next);
    ScoreResult result = table.play();
    assertEquals(List.of(earlier.first()), wakeSteps(result).stream().map(ScoreStep::at).toList());
    assertEquals(0, result.souls());
  }

  @Test
  void thePuristCanSuppressWakePipsWithoutSuppressingTheInlay() {
    TableState table = table(new Purist());
    Stone gold = handStone(table, 0, 2, 2, Inlay.GOLD);
    Stone wake = handStone(table, 1, 2, 3, Inlay.WAKE);
    PlacedStone earlier = set(table, gold, 3, 0, 4, 0);
    table.play();
    Placement next = move(table, wake, earlier, JoinKind.MATCH);
    assertEquals(new ScoringEngine.WakePreview(earlier, 0), ScoringEngine.previewWake(table, next));
    table.stage(next);
    ScoreResult result = table.play();
    assertEquals(List.of(0.0), wakeSteps(result).stream().map(ScoreStep::points).toList());
    assertEquals(2, result.souls());
  }

  @Test
  void ossaCanSellWakeAsAnEnchantment() {
    RunState run = LongStream.rangeClosed(1, 40).mapToObj(seed -> RunState.start(BagType.BONE, seed))
        .filter(candidate -> candidate.openShop().items().contains(new EnchantItem(Inlay.WAKE, 5)))
        .findFirst().orElseThrow();
    Shop shop = run.openShop();
    EnchantItem offer = shop.items().stream().filter(EnchantItem.class::isInstance)
        .map(EnchantItem.class::cast).filter(item -> item.inlay() == Inlay.WAKE).findFirst().orElseThrow();
    run.addSouls(5);
    Stone target = run.bag().getFirst();
    assertTrue(shop.enchant(offer, target));
    assertSame(Inlay.WAKE, target.inlay());
  }

  private static TableState table(Boss boss) {
    RunState run = RunState.start(BagType.BONE, 42);
    return run.startTable(new TableOffer(TableKind.FIRST, TableModifier.PLAIN, boss, Layouts.OPEN, 100000, 1));
  }

  private static Stone handStone(TableState table, int index, int top, int bottom, Inlay inlay) {
    Stone stone = table.hand().get(index);
    stone.setPips(top, bottom);
    stone.setInlay(inlay);
    return stone;
  }

  private static PlacedStone set(TableState table, Stone stone, int x1, int y1, int x2, int y2) {
    return table.stage(table.legalMoves(stone).stream()
        .filter(move -> move.first().equals(new Pos(x1, y1)) && move.second().equals(new Pos(x2, y2)))
        .filter(Placement::firstIsTop).findFirst().orElseThrow());
  }

  private static Placement move(TableState table, Stone stone, PlacedStone owner, JoinKind join) {
    return table.legalMoves(stone).stream()
        .filter(move -> move.join() == join && move.end().owner() == owner).findFirst().orElseThrow();
  }

  private static List<ScoreStep> wakeSteps(ScoreResult score) {
    return score.steps().stream().filter(step -> step.source().equals(ScoringEngine.WAKE)).toList();
  }
}
