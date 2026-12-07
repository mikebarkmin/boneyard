package boneyard.core.run;

import boneyard.core.content.BagType;
import boneyard.core.content.Boss;
import boneyard.core.content.Bosses;
import boneyard.core.content.Builds;
import boneyard.core.content.GraveEvent;
import boneyard.core.content.HouseRule;
import boneyard.core.content.HouseRules;
import boneyard.core.content.Layouts;
import boneyard.core.content.Rarity;
import boneyard.core.content.Stake;
import boneyard.core.content.TableModifier;
import boneyard.core.content.ToolType;
import boneyard.core.content.relics.Relics;
import boneyard.core.model.CellType;
import boneyard.core.model.Stone;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.PatternLevels;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Everything about one run: the bag, souls, house rules, tools, pattern levels and where in the
 * eight halls the player is. A run is fully determined by its seed and the player's choices.
 *
 * <p>Randomness comes in independent <em>streams</em>, each derived from the seed, its purpose and
 * its place in the run ({@link #stream}): the offers of crypt 3, the shop after its second plot, the
 * draw pile of a plot. So the same seed gives the same offers, shops, bosses and (for the same bag)
 * draws, no matter what the player did before or how often a screen asked for something.
 *
 * <p>The flow is: at the start one of three {@link #keepsakes()}; then {@link #offers()} to choose
 * a table, {@link #startTable(TableOffer)}, {@link #finishTable(TableState)} (after a boss: one of
 * three {@link #relicChoices()}), then a {@link Shop}, then {@link #advance()}, which may lead to a
 * {@link #event()} on the way.
 *
 * <p>Two things come from outside and are fixed for the run: the {@link Stake} (how deep the grave
 * is dug) and the content still locked for this player ({@link boneyard.core.content.Unlocks}).
 */
public final class RunState implements Serializable {

  private static final long serialVersionUID = 1L;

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
  /** The chance that something waits on the way to the second plot of a crypt. */
  private static final double EVENT_CHANCE = 0.5;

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
  private final Stake stake;
  private final Set<String> locked;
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
  /** The three gifts to choose from at the start, until one is taken or they are left. */
  private List<ShopItem> keepsakes;
  /** The boss relic held now (one at a time, in its own slot), or null. */
  private HouseRule relic;
  private List<HouseRule> relicChoices = List.of();
  private GraveEvent event;
  private final Set<GraveEvent> eventsSeen = EnumSet.noneOf(GraveEvent.class);

  private RunState(BagType bagType, long seed, Stake stake, Set<String> locked) {
    this.seed = seed;
    this.random = this.stream("setup");
    this.bagType = bagType;
    this.stake = stake;
    this.locked = Set.copyOf(locked);
    this.souls = stake.startSouls(START_SOULS);
    for (int a = 0; a <= 6; a++) {
      for (int b = a; b <= 6; b++) {
        this.bag.add(this.newStone(a, b));
      }
    }
    this.bosses = Bosses.forRun(this.stream("bosses"), HALLS, this.locked);
  }

  /** Starts a new run with a starting bag, at the surface, with everything unlocked. */
  public static RunState start(BagType bagType, long seed) {
    return start(bagType, seed, Stake.SURFACE, Set.of());
  }

  /**
   * Starts a new run.
   *
   * @param stake how deep the grave is dug
   * @param locked content ids this player has not unlocked yet (see {@link boneyard.core.content.Unlocks})
   */
  public static RunState start(BagType bagType, long seed, Stake stake, Set<String> locked) {
    RunState run = new RunState(bagType, seed, stake, locked);
    bagType.setup(run);
    run.keepsakes = run.makeKeepsakes();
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
    double factor = this.targetFactor * this.stake.targetFactor();
    long base = Math.round(hallTarget(this.hall) * factor * (index == 1 ? 1.5 : 1));
    int rewardDelta = this.stake.rewardDelta();
    if (this.step == TableKind.BOSS) {
      Boss boss = this.currentBoss();
      long target = Math.round(hallTarget(this.hall) * factor * boss.targetFactor() * this.stake.bossFactor());
      return List.of(new TableOffer(TableKind.BOSS, TableModifier.PLAIN, boss, Layouts.OPEN, target,
          REWARDS[2] + rewardDelta));
    }
    List<TableModifier> pool = new ArrayList<>(List.of(TableModifier.values()));
    pool.remove(TableModifier.PLAIN);
    Random offerRandom = this.stream("offers", this.hall, index);
    Collections.shuffle(pool, offerRandom);
    List<TableOffer> result = new ArrayList<>();
    // one plain table, one with a twist: a real choice, never two bad options
    TableModifier[] mods = {TableModifier.PLAIN, pool.get(0)};
    for (TableModifier m : mods) {
      String[] layout = Layouts.ORDINARY.get(offerRandom.nextInt(Layouts.ORDINARY.size()));
      result.add(new TableOffer(this.step, m, null, layout, Math.round(base * m.targetFactor),
          REWARDS[index] + m.rewardBonus + rewardDelta));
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
    if (this.relic != null) {
      this.relic.onTableEnd(table);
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
    if (table.offer().kind() == TableKind.BOSS) {
      if (this.relic != null && this.relic.tier() < HouseRule.MAX_TIER) {
        this.relic.raiseTier();
      }
      this.relicChoices = this.makeRelicChoices(table.offer().boss());
    }
    return reward;
  }

  // ---- choices on the way: keepsakes, relics, events ---------------------------------------

  /**
   * One charm (never a rare one), one tool and one flash sheet worth two levels, free: the first
   * step of a build is the player's choice, not the shop's.
   */
  private List<ShopItem> makeKeepsakes() {
    Random r = this.stream("keepsakes");
    List<ShopItem> result = new ArrayList<>();
    HouseRule charm = this.randomCharm(r, false);
    if (charm != null) {
      result.add(new ShopItem.RuleItem(charm, 0));
    }
    List<ToolType> tools = this.availableTools();
    result.add(new ShopItem.ToolItem(tools.get(r.nextInt(tools.size())), 0));
    Pattern[] sheets = {Pattern.FIVES, Pattern.BERGEN, Pattern.CHAIN, Pattern.SPINNER, Pattern.MATADOR};
    result.add(new ShopItem.BookletItem(sheets[r.nextInt(sheets.length)], 0));
    return result;
  }

  /** @return the gifts to choose one from at the start of the run; empty once chosen */
  public List<ShopItem> keepsakes() {
    return this.keepsakes == null ? List.of() : Collections.unmodifiableList(this.keepsakes);
  }

  /** The levels a keepsake flash sheet gives. */
  public static final int KEEPSAKE_LEVELS = 2;

  /** Takes one of the keepsakes (or none, with null); the others are gone. */
  public void takeKeepsake(ShopItem item) {
    if (item != null && this.keepsakes != null && this.keepsakes.contains(item)) {
      switch (item) {
        case ShopItem.RuleItem r -> this.addRule(r.rule());
        case ShopItem.ToolItem t -> this.addTool(t.tool());
        case ShopItem.BookletItem b -> this.levels.levelUp(b.pattern(), KEEPSAKE_LEVELS);
        default -> throw new IllegalArgumentException("not a keepsake: " + item);
      }
    }
    this.keepsakes = null;
  }

  private List<HouseRule> makeRelicChoices(Boss boss) {
    List<HouseRule> choices = new ArrayList<>(Relics.choices(boss.id(), this.relic, this.stream("relic", this.hall)));
    choices.removeIf(r -> this.locked.contains("boss:" + Relics.bossOf(r.id())));
    return choices;
  }

  /** @return the relics left behind by the boss just beaten; empty when there is nothing to choose */
  public List<HouseRule> relicChoices() {
    return Collections.unmodifiableList(this.relicChoices);
  }

  /** Takes a relic (it replaces the one held), or leaves them all with null. */
  public void takeRelic(HouseRule choice) {
    if (choice != null && this.relicChoices.contains(choice)) {
      this.relic = choice;
    }
    this.relicChoices = List.of();
  }

  /** @return the boss relic held now, or null */
  public HouseRule relic() {
    return this.relic;
  }

  /** For tests and the tutorial: sets the relic directly. */
  public void setRelic(HouseRule relic) {
    this.relic = relic;
  }

  /** @return the event waiting on the way to the next plot, or null */
  public GraveEvent event() {
    return this.event;
  }

  /**
   * Takes a choice of the waiting event.
   *
   * @param option 0 or 1; -1 leaves it alone
   * @return what happened, or null when it was left alone
   */
  public GraveEvent.Outcome resolveEvent(int option) {
    GraveEvent e = this.event;
    if (e == null) {
      return null;
    }
    this.event = null;
    return option < 0 ? null : e.choose(option, this, this.stream("event.choice", this.hall));
  }

  /** For tests and the debug tour: puts an event on the way. */
  public void setEvent(GraveEvent event) {
    this.event = event;
  }

  /** @return the events met so far this run */
  public Set<GraveEvent> eventsSeen() {
    return Collections.unmodifiableSet(this.eventsSeen);
  }

  private void maybeEvent() {
    Random r = this.stream("event", this.hall);
    if (r.nextDouble() >= EVENT_CHANCE) {
      return;
    }
    List<GraveEvent> pool = new ArrayList<>(List.of(GraveEvent.values()));
    pool.removeAll(this.eventsSeen);
    if (pool.isEmpty()) {
      pool.addAll(List.of(GraveEvent.values()));
    }
    this.event = pool.get(r.nextInt(pool.size()));
    this.eventsSeen.add(this.event);
  }

  /**
   * @param includeRare whether rare and epic charms may come up
   * @return a random charm the run does not have and the player has unlocked, or null
   */
  public HouseRule randomCharm(Random r, boolean includeRare) {
    Set<String> exclude = new HashSet<>(this.lockedOf("rule:"));
    exclude.addAll(this.maxedCharms());
    if (!includeRare) {
      HouseRules.all().stream().filter(h -> h.rarity() == Rarity.RARE || h.rarity() == Rarity.EPIC)
          .forEach(h -> exclude.add(h.id()));
    }
    return HouseRules.random(r, exclude, this.favouredCharms(), this.ownedCharms());
  }

  /** @return the kinds of charm held */
  public Set<String> ownedCharms() {
    Set<String> owned = new HashSet<>();
    for (HouseRule h : this.rules) {
      owned.add(h.id());
    }
    return owned;
  }

  /** @return the kinds held only at the highest tier: no copy of them could merge any more */
  public Set<String> maxedCharms() {
    Set<String> maxed = new HashSet<>();
    for (HouseRule h : this.rules) {
      if (this.rules.stream().filter(o -> o.id().equals(h.id())).allMatch(o -> o.tier() == HouseRule.MAX_TIER)) {
        maxed.add(h.id());
      }
    }
    return maxed;
  }

  /** @return the charms of the builds the player has begun (see {@link Builds}) */
  public Set<String> favouredCharms() {
    Set<String> owned = new HashSet<>();
    for (HouseRule h : this.rules) {
      owned.add(h.id());
    }
    return Builds.related(owned);
  }

  /** @return the tools the player has unlocked */
  public List<ToolType> availableTools() {
    List<ToolType> result = new ArrayList<>();
    for (ToolType t : ToolType.values()) {
      if (!this.locked.contains("tool:" + t.id())) {
        result.add(t);
      }
    }
    return result;
  }

  /** @return the ids of one kind ("rule:", "tool:", "boss:") still locked, without the prefix */
  public Set<String> lockedOf(String prefix) {
    Set<String> result = new HashSet<>();
    for (String id : this.locked) {
      if (id.startsWith(prefix)) {
        result.add(id.substring(prefix.length()));
      }
    }
    return result;
  }

  public Stake stake() {
    return this.stake;
  }

  /** @return the content ids locked for this run */
  public Set<String> locked() {
    return this.locked;
  }

  public Shop openShop() {
    return new Shop(this, this.stream("shop", this.hall, this.step.ordinal()));
  }

  /** Moves on to the next table, or the next hall, or wins the run after the last boss. */
  public void advance() {
    this.offers = null;
    this.relicChoices = List.of();
    if (this.step == TableKind.FIRST) {
      this.maybeEvent();
    }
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

  /** @return how many charms the run can hold: five, one less in a narrow grave */
  public int ruleSlots() {
    return RULE_SLOTS + this.stake.ruleSlotsDelta();
  }

  public boolean hasRuleSlot() {
    return this.rules.size() < this.ruleSlots();
  }

  /** @return the held charm this one would merge into (same kind and tier), or null */
  public HouseRule mergeTarget(HouseRule rule) {
    for (HouseRule h : this.rules) {
      if (h.mergesWith(rule)) {
        return h;
      }
    }
    return null;
  }

  /** @return whether the run can take this charm: a free slot, or one held to merge it into */
  public boolean canTakeRule(HouseRule rule) {
    return this.hasRuleSlot() || this.mergeTarget(rule) != null;
  }

  /**
   * Takes a charm. One of the same kind and tier merges with it into the next tier and keeps its
   * slot; if that one now matches another held charm, they merge too, in the slot further left.
   * Otherwise it needs a slot.
   */
  public void addRule(HouseRule rule) {
    HouseRule into = this.mergeTarget(rule);
    if (into == null) {
      if (this.hasRuleSlot()) {
        this.rules.add(rule);
      }
      return;
    }
    into.absorb(rule);
    // a cascade keeps the slot further left
    for (HouseRule other = this.mergeTarget(into); other != null; other = this.mergeTarget(into)) {
      HouseRule keep = this.rules.indexOf(other) < this.rules.indexOf(into) ? other : into;
      HouseRule gone = keep == into ? other : into;
      this.rules.remove(gone);
      keep.absorb(gone);
      into = keep;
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
      pool.removeIf(b -> this.locked.contains("boss:" + b.id()));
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
    return this.shopDiscount - this.stake.priceMarkup();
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
