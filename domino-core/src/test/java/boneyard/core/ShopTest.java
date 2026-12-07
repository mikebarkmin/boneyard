package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import boneyard.core.content.BagType;
import boneyard.core.model.Inlay;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.Shop;
import boneyard.core.run.ShopItem.EnchantItem;
import boneyard.core.run.ShopItem;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShopTest {

  /** @return the first enchantment on the counter, rerolling (for free) until there is one */
  private static EnchantItem firstEnchantment(Shop shop) {
    for (int i = 0; i < 50; i++) {
      java.util.Optional<EnchantItem> e = shop.items().stream().filter(x -> x instanceof EnchantItem)
          .map(x -> (EnchantItem) x).findFirst();
      if (e.isPresent()) {
        return e.get();
      }
      shop.run().addSouls(shop.rerollPrice());
      shop.reroll();
    }
    throw new AssertionError("no enchantment in 50 rerolls");
  }

  @Test
  void theCounterHasSixOpenSpots() {
    java.util.Set<Class<?>> kinds = new java.util.HashSet<>();
    for (long seed = 1; seed < 40; seed++) {
      Shop shop = RunState.start(BagType.BONE, seed).openShop();
      assertEquals(Shop.SPOTS, shop.items().size());
      shop.items().forEach(i -> kinds.add(i.getClass()));
    }
    // any spot can hold any kind of offer; no flash sheets: patterns are levelled at Ossa's
    assertEquals(5, kinds.size());
    assertFalse(kinds.contains(boneyard.core.run.ShopItem.BookletItem.class));
  }

  @Test
  void anyPatternCanBeLevelledDearerEachTime() {
    RunState run = RunState.start(BagType.BONE, 3);
    run.addSouls(100);
    Shop shop = run.openShop();
    boneyard.core.scoring.Pattern chain = boneyard.core.scoring.Pattern.CHAIN;
    int level = run.levels().get(chain);
    int price = shop.levelPrice(chain);
    int souls = run.souls();
    assertTrue(shop.levelUp(chain));
    assertEquals(level + 1, run.levels().get(chain));
    assertEquals(souls - price, run.souls());
    assertTrue(shop.levelPrice(chain) >= price);
  }

  @Test
  void aBoughtSpotStaysEmptyUntilTheNextReroll() {
    RunState run = RunState.start(BagType.BONE, 3);
    run.addSouls(100);
    Shop shop = run.openShop();
    ShopItem sheet = shop.items().stream().filter(i -> !(i instanceof EnchantItem)).findFirst().orElseThrow();
    int spot = shop.spots().indexOf(sheet);
    assertTrue(shop.buy(sheet));
    assertEquals(Shop.SPOTS, shop.spots().size());
    assertEquals(null, shop.spots().get(spot));
    assertEquals(Shop.SPOTS - 1, shop.items().size());
    assertTrue(shop.reroll());
    assertEquals(Shop.SPOTS, shop.items().size());
  }

  @Test
  void everyRerollCostsMoreThanTheLast() {
    RunState run = RunState.start(BagType.BONE, 3);
    run.addSouls(100);
    Shop shop = run.openShop();
    List<Integer> prices = new java.util.ArrayList<>();
    for (int i = 0; i < 5; i++) {
      prices.add(shop.rerollPrice());
      assertTrue(shop.reroll());
    }
    assertEquals(List.of(2, 3, 5, 8, 12), prices);
  }

  @Test
  void withTheReliquaryEnchantmentsComeMoreOften() {
    long with = 0;
    long without = 0;
    for (long seed = 1; seed < 60; seed++) {
      RunState run = RunState.start(BagType.BONE, seed);
      without += run.openShop().items().stream().filter(i -> i instanceof EnchantItem).count();
      run.addRule(boneyard.core.content.HouseRules.create("reliquary"));
      with += run.openShop().items().stream().filter(i -> i instanceof EnchantItem).count();
    }
    assertTrue(with > without * 1.4, with + " vs " + without);
  }

  @Test
  void anEnchantmentGoesOnTheChosenStoneAndCostsSouls() {
    RunState run = RunState.start(BagType.BONE, 3);
    run.addSouls(20);
    Shop shop = run.openShop();
    EnchantItem item = firstEnchantment(shop);
    Stone stone = run.bag().get(5);
    int before = run.souls();
    assertFalse(shop.buy(item), "an enchantment needs a stone");
    assertTrue(shop.enchant(item, stone));
    assertEquals(item.inlay(), stone.inlay());
    assertEquals(before - item.price(), run.souls());
    assertFalse(shop.items().contains(item));
  }

  @Test
  void noEnchantingWithoutSoulsOrOnAStoneOutsideTheBag() {
    RunState run = RunState.start(BagType.BONE, 3);
    Shop shop = run.openShop();
    EnchantItem item = firstEnchantment(shop);
    run.spend(run.souls());
    assertFalse(shop.enchant(item, run.bag().get(0)));
    run.addSouls(20);
    assertFalse(shop.enchant(item, new Stone(999, 1, 2)));
    assertTrue(shop.enchant(item, run.bag().get(0)));
  }

  @Test
  void aHeldOfferStaysThroughRerollsAndIntoTheNextVisit() {
    RunState run = RunState.start(BagType.BONE, 5);
    run.addSouls(100);
    Shop shop = run.openShop();
    ShopItem charm = shop.spots().get(0);
    ShopItem other = shop.spots().get(1);
    shop.toggleHold(0);
    assertTrue(shop.isHeld(0));
    shop.reroll();
    assertTrue(shop.spots().get(0) == charm, "a held offer survives a reroll");
    assertFalse(shop.spots().get(1) == other, "the others are new");
    Shop next = run.openShop();
    assertTrue(next.spots().get(0) == charm, "and it waits in the next visit");
    assertTrue(next.isHeld(0));
    assertTrue(next.buy(charm));
    assertFalse(next.isHeld(0));
    assertTrue(run.heldOffers().stream().allMatch(o -> o == null), "bought: nothing held any more");
  }

  @Test
  void lettingGoOfAnOfferFreesItsSpot() {
    RunState run = RunState.start(BagType.BONE, 6);
    run.addSouls(100);
    Shop shop = run.openShop();
    ShopItem sheet = shop.spots().get(4);
    shop.toggleHold(4);
    shop.toggleHold(4);
    assertFalse(shop.isHeld(4));
    shop.reroll();
    shop.reroll();
    shop.reroll();
    // three rerolls of a let-go spot: a chance it comes back the same, but not the same object
    assertFalse(shop.spots().get(4) == sheet);
  }
}
