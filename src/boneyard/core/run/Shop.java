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

  public static final int FIRST_REROLL_PRICE = 2;

  /** What the bone artist can work into a stone, and what it costs before discounts. */
  private static final Inlay[] ENCHANTMENTS = {Inlay.GOLD, Inlay.ROTTEN, Inlay.IRON, Inlay.WILD, Inlay.EMBER,
      Inlay.LUCKY, Inlay.WAKE};

  /** @return the price of an enchantment before the bag's discount */
  public static int enchantPrice(Inlay inlay) {
    return switch (inlay) {
      case IRON -> 3;
      case GOLD, EMBER -> 4;
      case ROTTEN, LUCKY, WAKE -> 5;
      case WILD -> 6;
      case NONE -> 0;
    };
  }

  private final RunState run;
  private final Random random;
  private final List<ShopItem> items = new ArrayList<>();
  private final List<ShopItem> spots = new ArrayList<>();
  private int rerolls;
  private int rerollPrice = FIRST_REROLL_PRICE;

  Shop(RunState run, Random random) {
    this.run = run;
    this.random = random;
    this.fill();
  }

  /**
   * @return the tier of a charm on the counter: only tier I in the first two crypts, then now and
   *     then a higher one (it costs what its copies would), tier IV only in endless mode
   */
  private int rollTier() {
    double roll = this.random.nextDouble();
    int hall = this.run.hall();
    if (hall > RunState.HALLS && roll < 0.03) {
      return 4;
    }
    if (hall >= 5 && roll < (hall >= 7 ? 0.12 : 0.06)) {
      return 3;
    }
    if (hall >= 3 && roll < (hall >= 7 ? 0.4 : hall >= 5 ? 0.3 : 0.15)) {
      return 2;
    }
    return 1;
  }

  private int price(int base) {
    return Math.max(1, base - this.run.shopDiscount());
  }

  /** The number of offers on Ossa's counter. A bought offer leaves its spot empty until a reroll. */
  public static final int SPOTS = 6;

  /** How often each kind of offer fills a spot: charm, enchantment, stone, tool, grave good. */
  private static final int[] KIND_WEIGHTS = {45, 20, 13, 10, 12};

  /**
   * Fills the counter: six spots, each with an offer of any kind (a charm, an enchantment, a stone,
   * a tool or a grave good), drawn by {@link #KIND_WEIGHTS}. The Reliquary doubles
   * the chance of enchantments. Few spots, as in a roguelike shop: what is missing is found by
   * rerolling, and every reroll in a visit costs more than the last. A held spot keeps its offer (see
   * {@link #toggleHold}); the random numbers are drawn all the same, so holding changes nothing else
   * on the counter. Patterns are levelled at Ossa's, any of them, through {@link #levelUp}.
   */
  private void fill() {
    List<ShopItem> held = this.run.heldOffers();
    Set<String> exclude = new HashSet<>(this.run.lockedOf("rule:"));
    exclude.addAll(this.run.maxedCharms());
    List<Inlay> enchantments = new ArrayList<>(List.of(ENCHANTMENTS));
    Collections.shuffle(enchantments, this.random);
    boolean reliquary = this.run.rules().stream().anyMatch(r -> r.id().equals("reliquary"));
    int[] weights = KIND_WEIGHTS.clone();
    if (reliquary) {
      weights[1] *= 2;
    }
    if (!this.run.hasToolSlot()) {
      weights[3] = 0;
    }
    int total = 0;
    for (int w : weights) {
      total += w;
    }
    List<ShopItem> fresh = new ArrayList<>();
    for (int i = 0; i < SPOTS; i++) {
      int roll = this.random.nextInt(total);
      int kind = 0;
      while (roll >= weights[kind]) {
        roll -= weights[kind];
        kind++;
      }
      fresh.add(switch (kind) {
        case 0 -> this.randomCharm(exclude);
        case 1 -> {
          Inlay inlay = enchantments.isEmpty() ? ENCHANTMENTS[this.random.nextInt(ENCHANTMENTS.length)]
              : enchantments.remove(0);
          yield new EnchantItem(inlay, this.price(enchantPrice(inlay)));
        }
        case 2 -> this.randomStone();
        case 3 -> {
          List<ToolType> tools = this.run.availableTools();
          ToolType tool = tools.get(this.random.nextInt(tools.size()));
          yield new ToolItem(tool, this.price(tool.price));
        }
        default -> {
          CellType[] cells = CellType.shopTypes();
          CellType cell = cells[this.random.nextInt(cells.length)];
          yield new CellItem(cell, this.price(cell == CellType.ECHO ? 7 : 5));
        }
      });
    }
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

  /** @return a charm for the counter, of a rolled tier, not one already on it; null if none is left */
  private RuleItem randomCharm(Set<String> exclude) {
    HouseRule rule = HouseRules.random(this.random, exclude, this.run.favouredCharms(), this.run.ownedCharms());
    int tier = this.rollTier();
    if (rule == null) {
      return null;
    }
    exclude.add(rule.id());
    rule.withTier(tier);
    return new RuleItem(rule, this.price(rule.price()));
  }

  /** @return what levelling a pattern up costs here: 4 souls at level 1, one more for every level */
  public int levelPrice(Pattern pattern) {
    return this.price(3 + this.run.levels().get(pattern));
  }

  /** @return whether a pattern can be levelled up now */
  public boolean canLevelUp(Pattern pattern) {
    return this.run.souls() >= this.levelPrice(pattern);
  }

  /** Levels a pattern up by one, whatever is on the counter: Ossa always has flash sheets to work from. */
  public boolean levelUp(Pattern pattern) {
    if (!this.canLevelUp(pattern) || !this.run.spend(this.levelPrice(pattern))) {
      return false;
    }
    this.run.levels().levelUp(pattern, 1);
    return true;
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
      stone.setInlay(ENCHANTMENTS[this.random.nextInt(ENCHANTMENTS.length)]);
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
      case RuleItem r -> this.run.canTakeRule(r.rule());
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

  /** @return the run this shop belongs to */
  public RunState run() {
    return this.run;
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

  public static int sellPrice(HouseRule rule) {
    return Math.max(1, rule.price() / 2);
  }

  public void sellRule(HouseRule rule) {
    if (this.run.rules().contains(rule)) {
      this.run.removeRule(rule);
      this.run.addSouls(sellPrice(rule));
    }
  }

  // ---- the save format ----------------------------------------------------------------------

  /** The shop in a save file. Public fields: the save format writes them as JSON. */
  public static final class Saved {
    public long random;
    public List<ShopItem.Saved> items = new ArrayList<>();
    /** The counter, spot by spot (null where an offer was bought). */
    public List<ShopItem.Saved> spots = new ArrayList<>();
    public int rerolls;
    public int rerollPrice = FIRST_REROLL_PRICE;
  }

  /**
   * @return this shop as save data. The stream is re-seeded to the saved seed, so the shop goes on
   *     from exactly where a restored shop would.
   */
  public Saved save(SaveIds ids) {
    Saved saved = new Saved();
    saved.random = this.random.nextLong();
    this.random.setSeed(saved.random);
    for (ShopItem item : this.items) {
      saved.items.add(ShopItem.save(item, ids));
    }
    for (ShopItem item : this.spots) {
      saved.spots.add(item == null ? null : ShopItem.save(item, ids));
    }
    saved.rerolls = this.rerolls;
    saved.rerollPrice = this.rerollPrice;
    return saved;
  }

  /** Rebuilds a shop from its save data; the counter is as it was saved, nothing is rolled anew. */
  public static Shop restore(Saved saved, RunState run, Restore restore) {
    return new Shop(run, saved, restore);
  }

  private Shop(RunState run, Saved saved, Restore restore) {
    this.run = run;
    this.random = new Random(saved.random);
    for (ShopItem.Saved item : saved.items) {
      this.items.add(restore.item(item));
    }
    for (ShopItem.Saved item : saved.spots) {
      this.spots.add(item == null ? null : restore.item(item));
    }
    this.rerolls = saved.rerolls;
    this.rerollPrice = saved.rerollPrice;
  }
}
