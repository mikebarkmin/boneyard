package boneyard.core.run;

import boneyard.core.content.BagType;
import boneyard.core.content.Boss;
import boneyard.core.content.Bosses;
import boneyard.core.content.HouseRule;
import boneyard.core.content.Layouts;
import boneyard.core.content.TableModifier;
import boneyard.core.content.ToolType;
import boneyard.core.model.CellType;
import boneyard.core.model.Stone;
import boneyard.core.scoring.PatternLevels;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Everything about one run: the bag, souls, house rules, tools, pattern levels and where in the
 * eight halls the player is. A run is fully determined by its seed and the player's choices.
 *
 * <p>Randomness comes in independent <em>streams</em>, each derived from the seed, its purpose and
 * its place in the run ({@link #stream}): the offers of crypt 3, the shop after its second plot, the
 * draw pile of a plot. So the same seed gives the same offers, shops, bosses and (for the same bag)
 * draws, no matter what the player did before or how often a screen asked for something.
 *
 * <p>The flow is: {@link #offers()} to choose a table, {@link #startTable(TableOffer)},
 * {@link #finishTable(TableState)}, then a {@link Shop}, then {@link #advance()}.
 */
public final class RunState {

  public static final int HALLS = 8;
  public static final int RULE_SLOTS = 5;
  public static final int TOOL_SLOTS = 2;
  public static final int BASE_HAND = 7;
  public static final int BASE_PLAYS = 4;
  public static final int BASE_KNOCKS = 3;
  public static final int BASE_STONES_PER_PLAY = 3;
  public static final int START_SOULS = 4;

  /**
   * The score line of the first table of each crypt (hall); the second is x1.5, the boss x2. It
   * grows about 240 times over the eight crypts, so the player's power has to grow by
   * multiplying (x Mult charms, enchantments, pattern levels), not just by adding.
   */
  private static final long[] HALL_TARGETS = {200, 450, 1100, 2600, 6400, 14000, 27000, 48000};
  /** Endless mode: each further crypt x2, and the step itself grows a little every crypt. */
  private static final double ENDLESS_GROWTH = 2.0;
  private static final double ENDLESS_ACCELERATION = 1.08;
  private static final int[] REWARDS = {3, 4, 5};
  private static final String[][] LAYOUTS = {Layouts.OPEN, Layouts.OPEN, Layouts.DIAMOND};

  private final long seed;
  private final Random random;
  private final BagType bagType;
  private final List<Stone> bag = new ArrayList<>();
  private final List<HouseRule> rules = new ArrayList<>();
  private final List<ToolType> tools = new ArrayList<>();
  private final PatternLevels levels = new PatternLevels();
  private final List<CellType> cellUpgrades = new ArrayList<>();
  private final List<Boss> bosses;
  private final RunStats stats = new RunStats();
  private int souls = START_SOULS;
  private int hall = 1;
  private TableKind step = TableKind.FIRST;
  private int nextStoneId;
  private int shopDiscount;
  private double targetFactor = 1;
  private int playsBonus;
  private int knocksBonus;
  private int handBonus;
  private List<TableOffer> offers;
  /** Offers held in Ossa's studio, spot by spot (null: not held). */
  private final List<ShopItem> heldOffers = new ArrayList<>(Collections.nCopies(Shop.SPOTS, null));
  private boolean over;
  private boolean won;
  private boolean endless;

  private RunState(BagType bagType, long seed) {
    this.seed = seed;
    this.random = this.stream("setup");
    this.bagType = bagType;
    for (int a = 0; a <= 6; a++) {
      for (int b = a; b <= 6; b++) {
        this.bag.add(this.newStone(a, b));
      }
    }
    this.bosses = Bosses.forRun(this.stream("bosses"), HALLS);
  }

  /** Starts a new run with a starting bag. */
  public static RunState start(BagType bagType, long seed) {
    RunState run = new RunState(bagType, seed);
    bagType.setup(run);
    return run;
  }

  // ---- the flow of a run ------------------------------------------------------------------

  /** @return the tables to choose from now: two normal tables, or the boss */
  public List<TableOffer> offers() {
    if (this.offers == null) {
      this.offers = this.makeOffers();
    }
    return this.offers;
  }

  private List<TableOffer> makeOffers() {
    int index = this.step.ordinal();
    long base = Math.round(hallTarget(this.hall) * this.targetFactor * (index == 1 ? 1.5 : 1));
    if (this.step == TableKind.BOSS) {
      Boss boss = this.currentBoss();
      long target = Math.round(hallTarget(this.hall) * this.targetFactor * boss.targetFactor());
      return List.of(new TableOffer(TableKind.BOSS, TableModifier.PLAIN, boss, Layouts.OPEN, target, REWARDS[2]));
    }
    List<TableModifier> pool = new ArrayList<>(List.of(TableModifier.values()));
    pool.remove(TableModifier.PLAIN);
    Random offerRandom = this.stream("offers", this.hall, index);
    Collections.shuffle(pool, offerRandom);
    List<TableOffer> result = new ArrayList<>();
    // one plain table, one with a twist: a real choice, never two bad options
    TableModifier[] mods = {TableModifier.PLAIN, pool.get(0)};
    for (TableModifier m : mods) {
      String[] layout = LAYOUTS[offerRandom.nextInt(LAYOUTS.length)];
      result.add(new TableOffer(this.step, m, null, layout, Math.round(base * m.targetFactor),
          REWARDS[index] + m.rewardBonus));
    }
    return result;
  }

  /** @return the score line of the first table of a crypt; past crypt 8 it grows ever faster */
  public static double hallTarget(int hall) {
    if (hall <= HALLS) {
      return HALL_TARGETS[hall - 1];
    }
    int beyond = hall - HALLS;
    return HALL_TARGETS[HALLS - 1] * Math.pow(ENDLESS_GROWTH, beyond) * Math.pow(ENDLESS_ACCELERATION,
        (double) beyond * beyond);
  }

  public TableState startTable(TableOffer offer) {
    return new TableState(this, offer);
  }

  /** Pays the reward of a won table, or ends the run. */
  public TableReward finishTable(TableState table) {
    for (HouseRule rule : List.copyOf(this.rules)) {
      rule.onTableEnd(table);
    }
    for (Stone s : table.destroyed()) {
      this.bag.remove(s);
    }
    if (!table.isWon()) {
      this.over = true;
      return new TableReward(false, 0, 0, table.destroyed().size());
    }
    TableReward reward = new TableReward(true, table.offer().reward(), Math.max(0, table.playsLeft()),
        table.destroyed().size());
    this.souls += reward.total();
    this.stats.recordWin(table.offer().kind() == TableKind.BOSS);
    return reward;
  }

  public Shop openShop() {
    return new Shop(this, this.stream("shop", this.hall, this.step.ordinal()));
  }

  /** Moves on to the next table, or the next hall, or wins the run after the last boss. */
  public void advance() {
    this.offers = null;
    if (this.step == TableKind.BOSS) {
      if (this.hall == HALLS && !this.endless) {
        this.over = true;
        this.won = true;
        return;
      }
      this.hall++;
      this.step = TableKind.FIRST;
    } else {
      this.step = TableKind.values()[this.step.ordinal() + 1];
    }
  }

  // ---- state ------------------------------------------------------------------------------

  public long seed() {
    return this.seed;
  }

  /** @return the stream for setting up the run (the starting bag) */
  public Random random() {
    return this.random;
  }

  /**
   * @param purpose what the numbers are for, e.g. "shop" or "draw"
   * @param place where in the run, e.g. crypt and plot
   * @return a random stream that depends only on the seed, the purpose and the place
   */
  public Random stream(String purpose, int... place) {
    long h = SeedCode.mix(this.seed ^ 0x9e3779b97f4a7c15L);
    for (int i = 0; i < purpose.length(); i++) {
      h = SeedCode.mix(h ^ purpose.charAt(i));
    }
    for (int p : place) {
      h = SeedCode.mix(h ^ (p + 0x51ed27L));
    }
    return new Random(h);
  }

  public BagType bagType() {
    return this.bagType;
  }

  public List<Stone> bag() {
    return this.bag;
  }

  public Stone newStone(int top, int bottom) {
    return new Stone(this.nextStoneId++, top, bottom);
  }

  public void removeStone(Stone stone) {
    this.bag.remove(stone);
  }

  public List<HouseRule> rules() {
    return Collections.unmodifiableList(this.rules);
  }

  public boolean hasRuleSlot() {
    return this.rules.size() < RULE_SLOTS;
  }

  public void addRule(HouseRule rule) {
    if (this.hasRuleSlot()) {
      this.rules.add(rule);
    }
  }

  public void removeRule(HouseRule rule) {
    this.rules.remove(rule);
  }

  /** Moves a rule one slot to the left or right: the order of rules matters. */
  public void moveRule(HouseRule rule, int by) {
    int i = this.rules.indexOf(rule);
    int j = i + by;
    if (i >= 0 && j >= 0 && j < this.rules.size()) {
      Collections.swap(this.rules, i, j);
    }
  }

  public List<ToolType> tools() {
    return Collections.unmodifiableList(this.tools);
  }

  public boolean hasToolSlot() {
    return this.tools.size() < TOOL_SLOTS;
  }

  public void addTool(ToolType tool) {
    if (this.hasToolSlot()) {
      this.tools.add(tool);
    }
  }

  public void removeTool(ToolType tool) {
    this.tools.remove(tool);
  }

  public PatternLevels levels() {
    return this.levels;
  }

  public List<CellType> cellUpgrades() {
    return this.cellUpgrades;
  }

  public int souls() {
    return this.souls;
  }

  public void addSouls(int amount) {
    this.souls += amount;
  }

  public boolean spend(int amount) {
    if (amount > this.souls) {
      return false;
    }
    this.souls -= amount;
    return true;
  }

  public int hall() {
    return this.hall;
  }

  public TableKind step() {
    return this.step;
  }

  public Boss currentBoss() {
    while (this.bosses.size() < this.hall) {
      // endless mode: a random boss each crypt, and the King again every eighth
      List<Boss> pool = Bosses.regular();
      Random bossRandom = this.stream("boss", this.bosses.size() + 1);
      this.bosses.add(this.bosses.size() % HALLS == HALLS - 1 ? Bosses.create("king")
          : pool.get(bossRandom.nextInt(pool.size())));
    }
    return this.bosses.get(this.hall - 1);
  }

  public List<Boss> bosses() {
    return Collections.unmodifiableList(this.bosses);
  }

  public RunStats stats() {
    return this.stats;
  }

  public boolean isOver() {
    return this.over;
  }

  public boolean isWon() {
    return this.won;
  }

  /** @return whether the run goes on past the Boneyard King, crypt after crypt */
  public boolean isEndless() {
    return this.endless;
  }

  /**
   * After winning: keep digging. The run stays won and goes on, after the shop of the last boss,
   * with crypt 9 until a table is lost; the score lines grow ever faster (see {@link #hallTarget}).
   */
  public void continueEndless() {
    if (!this.won || this.endless) {
      return;
    }
    this.endless = true;
    this.over = false;
    // the step stays at the last boss: advance() after the shop moves on to crypt 9
  }

  /** @return the offers held in the shop, spot by spot, null where none is held */
  public List<ShopItem> heldOffers() {
    return Collections.unmodifiableList(this.heldOffers);
  }

  /** Holds an offer on a spot of the shop (null: lets it go). */
  void holdOffer(int spot, ShopItem item) {
    this.heldOffers.set(spot, item);
  }

  public int shopDiscount() {
    return this.shopDiscount;
  }

  public void setShopDiscount(int amount) {
    this.shopDiscount = amount;
  }

  public void setTargetFactor(double factor) {
    this.targetFactor = factor;
  }

  public int playsBonus() {
    return this.playsBonus;
  }

  public void setPlaysBonus(int bonus) {
    this.playsBonus = bonus;
  }

  public int knocksBonus() {
    return this.knocksBonus;
  }

  public void setKnocksBonus(int bonus) {
    this.knocksBonus = bonus;
  }

  public int handBonus() {
    return this.handBonus;
  }

  public void setHandBonus(int bonus) {
    this.handBonus = bonus;
  }
}
