package boneyard.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.content.HouseRules;
import boneyard.core.content.relics.Relics;
import boneyard.core.run.Shop;
import boneyard.core.run.TableReward;
import boneyard.core.run.Tutorial;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunSaveTest {

  @TempDir
  Path folder;

  @BeforeEach
  void root() {
    // SaveData reads this property on every call, so the tests write into the temp folder
    System.setProperty("scratch4j.saveDataRoot", this.folder.toAbsolutePath().toString());
    Session.daily = null;
  }

  @AfterAll
  static void clearRoot() {
    System.clearProperty("scratch4j.saveDataRoot");
  }

  @Test
  void restoresAStagedPlayWithItsUndoHistoryAndRunReferences() {
    var run = Tutorial.run();
    run.setRelic(Relics.create("sack").withTier(3));
    var table = Tutorial.table(run);
    var first = table.legalMoves(table.hand().getFirst()).getFirst();
    table.stage(first);
    long score = table.preview().total();
    LocalDate daily = LocalDate.of(2026, 12, 7);
    Session.daily = daily;
    RunSave.save(table, true, null);
    RunSave save = RunSave.load();

    assertTrue(save.tutorial());
    assertEquals(daily, save.daily());
    assertSame(save.run(), save.table().run());
    assertEquals(3, save.run().relic().tier());
    assertTrue(save.table().effects().contains(save.run().relic()));
    assertEquals(score, save.table().preview().total());
    var stone = save.table().pending().getFirst().stone();
    assertTrue(save.run().bag().stream().anyMatch(s -> s == stone));
    assertSame(stone, save.table().unstage().stone());
    assertTrue(save.table().pending().isEmpty());
    assertEquals(table.random().nextLong(), save.table().random().nextLong());
  }

  @Test
  void restoresARewardAndDoesNotNeedToPayItAgain() {
    var run = Tutorial.run();
    var table = Tutorial.table(run);
    table.debugWin();
    TableReward reward = run.finishTable(table);
    RunSave.save(table, true, reward);
    RunSave save = RunSave.load();

    assertEquals(reward, save.reward());
    assertEquals(run.souls(), save.run().souls());
    assertEquals(1, save.run().stats().tablesWon());
  }

  @Test
  void restoresTheSifterBonusAndResetsItAtTheNextPlot() {
    var run = Tutorial.run();
    run.addRule(HouseRules.create("grave_sifter").withTier(2));
    var table = Tutorial.table(run);
    table.knock(List.copyOf(table.hand().subList(0, 3)));
    var stone = table.hand().getFirst();
    table.stage(table.legalMoves(stone).getFirst());
    RunSave.save(table, true, null);
    RunSave save = RunSave.load();

    var preview = save.table().preview();
    assertEquals(1.55, preview.steps().stream().filter(step -> step.source().equals("rule.grave_sifter"))
        .findFirst().orElseThrow().multTimes(), 1e-9);
    assertEquals(preview.total(), save.table().preview().total());

    var next = save.run().startTable(save.run().offers().getFirst());
    next.stage(next.legalMoves(next.hand().getFirst()).getFirst());
    assertTrue(next.preview().steps().stream().noneMatch(step -> step.source().equals("rule.grave_sifter")));
  }

  @Test
  void restoresTheShopCounterAndSoulsAfterPurchases() {
    var run = Tutorial.run();
    run.addSouls(100);
    Shop shop = run.openShop();
    assertTrue(shop.reroll());
    int bought = java.util.stream.IntStream.range(0, Shop.SPOTS)
        .filter(i -> !(shop.spots().get(i) instanceof boneyard.core.run.ShopItem.EnchantItem))
        .findFirst().orElseThrow();
    assertTrue(shop.buy(shop.spots().get(bought)));
    RunSave.save(run, shop);
    RunSave save = RunSave.load();

    assertNull(save.shop().spots().get(bought));
    assertEquals(run.souls(), save.run().souls());
    assertEquals(shop.rerollPrice(), save.shop().rerollPrice());
    assertTrue(save.shop().reroll());
    assertTrue(save.run().souls() < run.souls());
    assertNotNull(save.shop().spots().get(bought));
  }
}
