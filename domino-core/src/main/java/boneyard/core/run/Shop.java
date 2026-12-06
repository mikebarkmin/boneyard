package boneyard.core.run;

import boneyard.core.content.HouseRule;
import boneyard.core.content.HouseRules;
import boneyard.core.content.ToolType;
import boneyard.core.model.CellType;
import boneyard.core.model.Inlay;
import boneyard.core.model.Stone;
import boneyard.core.run.ShopItem.BookletItem;
import boneyard.core.run.ShopItem.CellItem;
import boneyard.core.run.ShopItem.EnchantItem;
import boneyard.core.run.ShopItem.RuleItem;
import boneyard.core.run.ShopItem.StoneItem;
import boneyard.core.run.ShopItem.ToolItem;
import boneyard.core.scoring.Pattern;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The shop between tables: the bone artist's studio. She sells two house rules (charms), a stone,
 * a tool, two enchantments, a pattern booklet (a flash sheet) and a cell upgrade, and offers two
 * services: grinding a stone out of the bag and rerolling the offers.
 *
 * <p>Enchantments are the studio's heart: the player picks which stone of the bag gets one
 * ({@link #enchant}), so a bag can be built on purpose instead of hoping for a lucky stone.
 */
public final class Shop {

  public static final int REMOVE_PRICE = 3;
  public static final int FIRST_REROLL_PRICE = 2;

  /** What the bone artist can work into a stone, and what it costs before discounts. */
  private static final Inlay[] ENCHANTMENTS = {Inlay.GOLD, Inlay.ROTTEN, Inlay.IRON, Inlay.WILD, Inlay.EMBER,
      Inlay.LUCKY};

  /** @return the price of an enchantment before the bag's discount */
  public static int enchantPrice(Inlay inlay) {
    return switch (inlay) {
      case IRON -> 3;
      case GOLD, EMBER -> 4;
      case ROTTEN, LUCKY -> 5;
      case WILD -> 6;
      case NONE -> 0;
    };
  }

  private static final Pattern[] BOOKLETS = {Pattern.FIVES, Pattern.BERGEN, Pattern.DOUBLE_BERGEN, Pattern.LOCK,
      Pattern.CHAIN, Pattern.SPINNER, Pattern.BLANK_WALL, Pattern.MATADOR};

  private final RunState run;
  private final Random random;
  private final List<ShopItem> items = new ArrayList<>();
  private final List<ShopItem> spots = new ArrayList<>();
  private int rerolls;
  private int rerollPrice = FIRST_REROLL_PRICE;
  private boolean removedStone;

  Shop(RunState run, Random random) {
    this.run = run;
    this.random = random;
    this.fill();
  }

  private int price(int base) {
    return Math.max(1, base - this.run.shopDiscount());
  }

  /** The number of offers on Ossa's counter. A bought offer leaves its spot empty until a reroll. */
  public static final int SPOTS = 5;

  /**
   * Fills the counter: two charms, one enchantment, one flash sheet and one piece of goods (a stone,
   * a tool or a grave good, by chance). Few spots, as in a roguelike shop: what is missing is found
   * by rerolling, and every reroll in a visit costs more than the last. A held spot keeps its offer
   * (see {@link #toggleHold}); the random numbers are drawn all the same, so holding changes nothing
   * else on the counter.
   */
  private void fill() {
    List<ShopItem> held = this.run.heldOffers();
    Set<String> exclude = new HashSet<>();
    for (HouseRule r : this.run.rules()) {
      exclude.add(r.id());
    }
    for (ShopItem item : held) {
      if (item instanceof RuleItem r) {
        exclude.add(r.rule().id());
      }
    }
    List<ShopItem> fresh = new ArrayList<>();
    for (int i = 0; i < 2; i++) {
      HouseRule rule = HouseRules.random(this.random, exclude);
      if (rule != null) {
        exclude.add(rule.id());
      }
      fresh.add(rule == null ? null : new RuleItem(rule, this.price(rule.price())));
    }
    List<Inlay> enchantments = new ArrayList<>(List.of(ENCHANTMENTS));
    Collections.shuffle(enchantments, this.random);
    // the goods: the Reliquary wants enchanted stones, so with it they are a second enchantment
    boolean reliquary = this.run.rules().stream().anyMatch(r -> r.id().equals("reliquary"));
    int goods = this.random.nextInt(3);
    if (reliquary) {
      fresh.add(new EnchantItem(enchantments.get(1), this.price(enchantPrice(enchantments.get(1)))));
    } else if (goods == 0) {
      fresh.add(this.randomStone());
    } else if (goods == 1) {
      ToolType tool = ToolType.values()[this.random.nextInt(ToolType.values().length)];
      fresh.add(new ToolItem(tool, this.price(tool.price)));
    } else {
      CellType[] cells = CellType.shopTypes();
      CellType cell = cells[this.random.nextInt(cells.length)];
      fresh.add(new CellItem(cell, this.price(cell == CellType.ECHO ? 7 : 5)));
    }
    fresh.add(new EnchantItem(enchantments.get(0), this.price(enchantPrice(enchantments.get(0)))));
    // one flash sheet: levels are the steady way to grow (like planets)
    Pattern sheet = BOOKLETS[this.random.nextInt(BOOKLETS.length)];
    fresh.add(new BookletItem(sheet, this.price(3)));
    this.items.clear();
    this.spots.clear();
    for (int i = 0; i < SPOTS; i++) {
      ShopItem kept = i < held.size() ? held.get(i) : null;
      ShopItem item = kept != null ? kept : fresh.get(i);
      this.spots.add(item);
      if (item != null) {
        this.items.add(item);
      }
    }
  }

  /** @return the counter, spot by spot: an offer, or null where one was bought */
  public List<ShopItem> spots() {
    return Collections.unmodifiableList(this.spots);
  }

  /** @return whether the offer on this spot is held: it stays through rerolls and into the next visit */
  public boolean isHeld(int spot) {
    List<ShopItem> held = this.run.heldOffers();
    return spot < held.size() && held.get(spot) != null && held.get(spot) == this.spots.get(spot);
  }

  /**
   * Holds the offer on a spot, or lets it go. A held offer stays on its spot through rerolls and is
   * there again, for the same price, the next time Ossa opens her studio, until it is bought or let go.
   */
  public void toggleHold(int spot) {
    ShopItem item = this.spots.get(spot);
    if (item != null) {
      this.run.holdOffer(spot, this.isHeld(spot) ? null : item);
    }
  }

  private void sold(ShopItem item) {
    int spot = this.spots.indexOf(item);
    if (this.isHeld(spot)) {
      this.run.holdOffer(spot, null);
    }
    this.items.remove(item);
    this.spots.set(spot, null);
  }

  private StoneItem randomStone() {
    int max = this.random.nextInt(5) == 0 ? 9 : 6;
    Stone stone = this.run.newStone(this.random.nextInt(max + 1), this.random.nextInt(max + 1));
    int price = 3;
    if (this.random.nextInt(5) < 2) {
      Inlay[] inlays = {Inlay.GOLD, Inlay.ROTTEN, Inlay.IRON, Inlay.WILD, Inlay.EMBER, Inlay.LUCKY};
      stone.setInlay(inlays[this.random.nextInt(inlays.length)]);
      price += 2;
    }
    if (this.random.nextInt(4) == 0) {
      // now and then one with a ghost pip on each half: it counts two numbers at each end
      stone.addGhostPip();
      price += 2;
    }
    return new StoneItem(stone, this.price(price));
  }

  public List<ShopItem> items() {
    return Collections.unmodifiableList(this.items);
  }

  /** @return whether the item can be bought now (souls and free slots) */
  public boolean canBuy(ShopItem item) {
    if (!this.items.contains(item) || item.price() > this.run.souls()) {
      return false;
    }
    return switch (item) {
      case RuleItem r -> this.run.hasRuleSlot();
      case ToolItem t -> this.run.hasToolSlot();
      default -> true;
    };
  }

  /** Buys anything but an enchantment (that needs a stone: see {@link #enchant}). */
  public boolean buy(ShopItem item) {
    if (item instanceof EnchantItem || !this.canBuy(item) || !this.run.spend(item.price())) {
      return false;
    }
    switch (item) {
      case RuleItem r -> this.run.addRule(r.rule());
      case StoneItem s -> this.run.bag().add(s.stone());
      case ToolItem t -> this.run.addTool(t.tool());
      case BookletItem b -> this.run.levels().levelUp(b.pattern(), 1);
      case CellItem c -> this.run.cellUpgrades().add(c.cell());
      case EnchantItem e -> throw new IllegalStateException("enchantments need a stone");
    }
    this.sold(item);
    return true;
  }

  /** @return whether this stone can get this enchantment now (a stone of the bag, not already so) */
  public boolean canEnchant(EnchantItem item, Stone stone) {
    return this.canBuy(item) && this.run.bag().contains(stone) && stone.inlay() != item.inlay();
  }

  /** Works an enchantment into a stone of the bag; it replaces the stone's old inlay. */
  public boolean enchant(EnchantItem item, Stone stone) {
    if (!this.canEnchant(item, stone) || !this.run.spend(item.price())) {
      return false;
    }
    stone.setInlay(item.inlay());
    this.sold(item);
    return true;
  }

  public int rerollPrice() {
    return this.rerollPrice;
  }

  public boolean reroll() {
    if (!this.run.spend(this.rerollPrice)) {
      return false;
    }
    // 2, 3, 5, 8, 12, ...: each reroll of a visit costs one soul more than the step before
    this.rerolls++;
    this.rerollPrice += this.rerolls;
    this.fill();
    return true;
  }

  /** @return whether a stone can still be removed in this shop visit */
  public boolean canRemoveStone() {
    return !this.removedStone && this.run.souls() >= REMOVE_PRICE && this.run.bag().size() > 10;
  }

  /** Removes a stone from the bag for good (once per shop visit). */
  public boolean removeStone(Stone stone) {
    if (!this.canRemoveStone() || !this.run.spend(REMOVE_PRICE)) {
      return false;
    }
    this.run.removeStone(stone);
    this.removedStone = true;
    return true;
  }

  public static int sellPrice(HouseRule rule) {
    return Math.max(1, rule.price() / 2);
  }

  public void sellRule(HouseRule rule) {
    if (this.run.rules().contains(rule)) {
      this.run.removeRule(rule);
      this.run.addSouls(sellPrice(rule));
    }
  }
}
