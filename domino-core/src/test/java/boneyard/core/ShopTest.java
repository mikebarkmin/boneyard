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

  private static EnchantItem firstEnchantment(Shop shop) {
    return shop.items().stream().filter(i -> i instanceof EnchantItem).map(i -> (EnchantItem) i)
        .findFirst().orElseThrow();
  }

  @Test
  void theCounterHasFiveSpots() {
    for (long seed = 1; seed < 20; seed++) {
      Shop shop = RunState.start(BagType.BONE, seed).openShop();
      assertEquals(Shop.SPOTS, shop.items().size());
      assertEquals(2, shop.items().stream().filter(i -> i instanceof boneyard.core.run.ShopItem.RuleItem).count());
      assertEquals(1, shop.items().stream().filter(i -> i instanceof EnchantItem).count());
      assertEquals(1, shop.items().stream().filter(i -> i instanceof boneyard.core.run.ShopItem.BookletItem).count());
    }
  }

  @Test
  void aBoughtSpotStaysEmptyUntilTheNextReroll() {
    RunState run = RunState.start(BagType.BONE, 3);
    run.addSouls(100);
    Shop shop = run.openShop();
    ShopItem sheet = shop.items().stream().filter(i -> i instanceof boneyard.core.run.ShopItem.BookletItem)
        .findFirst().orElseThrow();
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
  void withTheReliquaryTheGoodsAreASecondEnchantment() {
    RunState run = RunState.start(BagType.BONE, 3);
    run.addRule(boneyard.core.content.HouseRules.create("reliquary"));
    Shop shop = run.openShop();
    assertEquals(Shop.SPOTS, shop.items().size());
    assertEquals(2, shop.items().stream().filter(i -> i instanceof EnchantItem).count());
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
