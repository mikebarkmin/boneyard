package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.content.BagType;
import boneyard.core.content.Boss;
import boneyard.core.content.GraveEvent;
import boneyard.core.content.HouseRule;
import boneyard.core.content.Layouts;
import boneyard.core.content.Stake;
import boneyard.core.content.TableModifier;
import boneyard.core.content.ToolType;
import boneyard.core.content.Unlocks;
import boneyard.core.content.relics.Relics;
import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Grid;
import boneyard.core.model.Pos;
import boneyard.core.run.Daily;
import boneyard.core.run.RunState;
import boneyard.core.run.Shop;
import boneyard.core.run.ShopItem;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableOffer;
import boneyard.core.run.TableState;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Depths, unlocks, keepsakes, relics, events, layouts, bags and the daily dig. */
class ReplayabilityTest {

  // ---- depths ------------------------------------------------------------------------------

  @Test
  void deeperGravesAskMore() {
    RunState surface = RunState.start(BagType.BONE, 5);
    RunState deep = RunState.start(BagType.BONE, 5, Stake.THE_DEEP, Set.of());
    assertTrue(deep.offers().get(0).target() > surface.offers().get(0).target());
    assertEquals(0, deep.souls());
    assertEquals(RunState.RULE_SLOTS - 1, deep.ruleSlots());
    assertEquals(surface.offers().get(0).reward() - 1, deep.offers().get(0).reward());
    TableState a = surface.startTable(surface.offers().get(0));
    TableState b = deep.startTable(deep.offers().get(0));
    assertEquals(a.knocksLeft() - 1, b.knocksLeft());
    long minus = b.grid().positions().stream().filter(p -> b.grid().cell(p).type() == CellType.MINUS).count();
    assertTrue(minus >= 2, "restless dead lay broken bones on ordinary plots");
  }

  @Test
  void theDeepTakesAPlayFromBosses() {
    RunState deep = RunState.start(BagType.BONE, 9, Stake.THE_DEEP, Set.of());
    RunState surface = RunState.start(BagType.BONE, 9);
    for (RunState run : List.of(deep, surface)) {
      run.advance();
      run.resolveEvent(-1);
      run.advance();
    }
    TableOffer bossDeep = deep.offers().get(0);
    TableOffer bossSurface = surface.offers().get(0);
    assertEquals(TableKind.BOSS, bossDeep.kind());
    assertEquals(deep.startTable(bossDeep).playsLeft() + 1, surface.startTable(bossSurface).playsLeft());
    assertTrue(bossDeep.target() > bossSurface.target() * 1.5);
  }

  @Test
  void greedyHandsRaisePrices() {
    RunState surface = RunState.start(BagType.BONE, 3);
    RunState greedy = RunState.start(BagType.BONE, 3, Stake.GREEDY_HANDS, Set.of());
    Shop a = surface.openShop();
    Shop b = greedy.openShop();
    ShopItem sheetA = a.spots().get(4);
    ShopItem sheetB = b.spots().get(4);
    assertEquals(sheetA.price() + 1, sheetB.price());
  }

  // ---- unlocks -----------------------------------------------------------------------------

  @Test
  void lockedContentNeverAppears() {
    Set<String> locked = Unlocks.locked(Set.of());
    for (long seed = 1; seed < 60; seed++) {
      RunState run = RunState.start(BagType.BONE, seed, Stake.SURFACE, locked);
      for (Boss boss : run.bosses()) {
        assertFalse(locked.contains("boss:" + boss.id()), boss.id());
      }
      for (int i = 0; i < 4; i++) {
        Shop shop = run.openShop();
        for (ShopItem item : shop.items()) {
          if (item instanceof ShopItem.RuleItem r) {
            assertFalse(locked.contains("rule:" + r.rule().id()), r.rule().id());
          }
          if (item instanceof ShopItem.ToolItem t) {
            assertFalse(locked.contains("tool:" + t.tool().id()), t.tool().id());
          }
        }
        run.addSouls(20);
        shop.reroll();
      }
    }
    assertEquals(Set.of("rule:hungry_grave"), Unlocks.unlockedBy("fives_streak"));
    assertTrue(Unlocks.locked(Set.of("fives_streak")).size() < locked.size());
  }

  // ---- keepsakes and relics ---------------------------------------------------------------

  @Test
  void aKeepsakeIsTakenOnce() {
    RunState run = RunState.start(BagType.BONE, 11);
    List<ShopItem> gifts = run.keepsakes();
    assertEquals(3, gifts.size());
    assertTrue(gifts.stream().allMatch(g -> g.price() == 0));
    ShopItem.BookletItem sheet = (ShopItem.BookletItem) gifts.get(2);
    int before = run.levels().get(sheet.pattern());
    run.takeKeepsake(sheet);
    assertEquals(before + RunState.KEEPSAKE_LEVELS, run.levels().get(sheet.pattern()));
    assertTrue(run.keepsakes().isEmpty());
    // the same seed offers the same gifts
    assertEquals(gifts.toString(), RunState.start(BagType.BONE, 11).keepsakes().toString());
  }

  @Test
  void aBeatenBossLeavesThreeRelics() {
    RunState run = RunState.start(BagType.BONE, 21);
    run.advance();
    run.resolveEvent(-1);
    run.advance();
    TableState table = run.startTable(run.offers().get(0));
    table.debugWin();
    run.finishTable(table);
    List<HouseRule> choices = run.relicChoices();
    assertEquals(3, choices.size());
    assertEquals(Relics.ofBoss(table.boss().id()).id(), choices.get(0).id(), "the boss's own relic comes first");
    run.takeRelic(choices.get(1));
    assertEquals(choices.get(1), run.relic());
    assertTrue(run.relicChoices().isEmpty());
    // the relic plays along on the next plot
    run.advance();
    TableState next = run.startTable(run.offers().get(0));
    assertTrue(next.effects().contains(run.relic()));
  }

  @Test
  void everyRelicScores() {
    for (HouseRule relic : Relics.all()) {
      RunState run = RunState.start(BagType.BONE, 4);
      run.setRelic(relic);
      TableState table = run.startTable(run.offers().get(0));
      table.stage(table.legalMoves(table.hand().get(0)).get(0));
      assertTrue(table.play().total() > 0, relic.id());
    }
  }

  @Test
  void equippedRelicLevelsUpForBossWinsUntilItReachesTierFour() {
    RunState run = RunState.start(BagType.BONE, 21);
    HouseRule relic = Relics.create("keystone");
    run.setRelic(relic);
    for (int hall = 1; hall <= 4; hall++) {
      TableState plot = run.startTable(run.offers().getFirst());
      plot.debugWin();
      run.finishTable(plot);
      assertEquals(hall, relic.tier());
      run.advance();
      run.resolveEvent(-1);
      run.advance();

      TableState boss = run.startTable(run.offers().getFirst());
      boss.debugWin();
      run.finishTable(boss);
      assertEquals(Math.min(hall + 1, HouseRule.MAX_TIER), relic.tier());
      assertEquals(relic.tier() + 1, relic.playsDelta());
      assertTrue(run.relicChoices().stream().allMatch(choice -> choice.tier() == 1));
      run.advance();
    }
  }

  // ---- events ------------------------------------------------------------------------------

  @Test
  void everyEventChoiceWorks() {
    for (GraveEvent event : GraveEvent.values()) {
      for (int option = 0; option < 2; option++) {
        for (long seed = 1; seed <= 6; seed++) {
          RunState run = RunState.start(BagType.BONE, seed);
          run.addSouls(10);
          if (event.canChoose(option, run)) {
            GraveEvent.Outcome outcome = event.choose(option, run, new java.util.Random(seed));
            assertNotNull(outcome.key(), event + " " + option);
            assertTrue(run.souls() >= 0);
          }
        }
      }
    }
  }

  @Test
  void eventsComeOnTheWayToTheSecondPlotAndRepeatWithTheSeed() {
    int met = 0;
    for (long seed = 1; seed <= 40; seed++) {
      RunState run = RunState.start(BagType.BONE, seed);
      assertNull(run.event());
      run.advance();
      if (run.event() != null) {
        met++;
        RunState again = RunState.start(BagType.BONE, seed);
        again.advance();
        assertEquals(run.event(), again.event());
        run.resolveEvent(-1);
        assertNull(run.event());
      }
    }
    assertTrue(met > 8 && met < 32, "about half the crypts have an event: " + met);
  }

  // ---- plots -------------------------------------------------------------------------------

  @Test
  void everyLayoutLeavesRoomAndOpens() {
    for (String[] layout : Layouts.ORDINARY) {
      assertEquals(Layouts.HEIGHT, layout.length);
      Grid grid = Grid.fromTemplate(layout);
      long free = grid.positions().stream().filter(p -> grid.cell(p).type() != CellType.WALL).count();
      assertTrue(free >= 36, "at least 36 usable cells: " + String.join("/", layout));
    }
    // over a run the plots differ
    Set<String> seen = new HashSet<>();
    for (long seed = 1; seed < 30; seed++) {
      RunState run = RunState.start(BagType.BONE, seed);
      run.offers().forEach(o -> seen.add(String.join("", o.layout())));
    }
    assertTrue(seen.size() >= 8, "many grounds: " + seen.size());
  }

  @Test
  void everyModifierStartsAPlot() {
    RunState run = RunState.start(BagType.BONE, 2);
    for (TableModifier m : TableModifier.values()) {
      TableState table = run.startTable(new TableOffer(TableKind.FIRST, m, null, Layouts.OPEN, 200, 3));
      assertFalse(table.isBlocked(), m.name());
      if (m == TableModifier.SETTLED) {
        assertEquals(1, table.grid().placed().size());
        assertFalse(table.grid().ends().isEmpty());
      }
      if (m == TableModifier.FOGGY) {
        long fog = table.grid().positions().stream().map(table.grid()::cell).filter(Cell::isFogged).count();
        assertEquals(10, fog);
      }
      if (m == TableModifier.SEVENS) {
        assertTrue(table.joinRules().seven());
      }
    }
  }

  // ---- bags --------------------------------------------------------------------------------

  @Test
  void theNewBags() {
    assertEquals(55, RunState.start(BagType.CHARNEL, 1).bag().size());
    RunState jet = RunState.start(BagType.JET, 1);
    assertEquals(13, jet.bag().size());
    assertTrue(jet.bag().stream().allMatch(s -> Math.abs(s.top() - s.bottom()) <= 1));
    RunState ash = RunState.start(BagType.ASH, 1);
    assertTrue(ash.bag().stream().allMatch(s -> s.ghostTop() + s.ghostBottom() == 1));
    for (BagType bag : List.of(BagType.CHARNEL, BagType.JET, BagType.ASH)) {
      RunState run = RunState.start(bag, 7);
      TableState table = run.startTable(run.offers().get(0));
      table.stage(table.legalMoves(table.hand().get(0)).get(0));
      assertTrue(table.play().total() > 0, bag.name());
    }
  }

  // ---- the daily dig -----------------------------------------------------------------------

  @Test
  void theDailyDigIsTheSameAllDay() {
    LocalDate day = LocalDate.of(2026, 12, 6);
    RunState a = Daily.start(day);
    RunState b = Daily.start(day);
    assertEquals(a.seed(), b.seed());
    assertEquals(a.bagType(), b.bagType());
    assertEquals(a.stake(), b.stake());
    assertEquals(a.offers().toString().length(), b.offers().toString().length());
    assertTrue(a.locked().isEmpty());
    Set<Long> seeds = new HashSet<>();
    for (int i = 0; i < 10; i++) {
      seeds.add(Daily.seed(day.plusDays(i)));
    }
    assertEquals(10, seeds.size());
  }

  @Test
  void theShopLeansTowardsTheBuild() {
    // with Muggins owned, the Fives charms come up more often than without
    int with = 0;
    int without = 0;
    Set<String> fives = Set.of("all_threes", "hungry_grave", "even_keel", "lucky_seven", "tally_marks");
    for (long seed = 1; seed < 400; seed++) {
      RunState plain = RunState.start(BagType.BONE, seed);
      RunState built = RunState.start(BagType.BONE, seed);
      built.addRule(boneyard.core.content.HouseRules.create("muggins"));
      without += count(plain.openShop(), fives);
      with += count(built.openShop(), fives);
    }
    assertTrue(with > without * 1.3, with + " vs " + without);
    assertTrue(ToolType.values().length > 0);
    assertTrue(new Pos(0, 0).neighbours().size() > 0);
  }

  private static int count(Shop shop, Set<String> ids) {
    return (int) shop.items().stream().filter(i -> i instanceof ShopItem.RuleItem r && ids.contains(r.rule().id()))
        .count();
  }
}
