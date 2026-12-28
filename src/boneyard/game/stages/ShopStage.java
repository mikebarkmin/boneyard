package boneyard.game.stages;

import boneyard.core.content.HouseRule;
import boneyard.core.content.ToolType;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.Shop;
import boneyard.core.run.ShopItem;
import boneyard.core.scoring.Pattern;

import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.RunSave;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.ui.IconSlot;
import boneyard.game.ui.Input;
import boneyard.game.ui.Label;
import boneyard.game.ui.LockToggle;
import boneyard.game.ui.Overlay;
import boneyard.game.ui.Panel;
import boneyard.game.ui.SoulCount;
import boneyard.game.ui.RarityLook;
import boneyard.game.ui.UiButton;
import boneyard.game.view.BoardStyle;
import boneyard.game.view.StoneSprite;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;

/**
 * The shop between plots: the bone artist's studio. She greets the player; her counter has six
 * spots, each with any kind of offer (charm, enchantment, flash sheet, stone, tool, grave good),
 * their descriptions as tooltips. A bought spot stays empty until a reroll, dearer each time. An
 * enchantment asks which stone of the bag gets it. On the right: the player's charms (right-click to
 * sell), tools and her services: grinding a stone away, levelling any pattern, rerolling, the bag.
 */
public class ShopStage extends BaseStage {

  private static final double CARD_W = 122;
  private static final double CARD_H = 130;
  /** Ossa's counter: six spots in two rows. */
  private static final double[][] CARD_SPOTS = {{-242, 34}, {-111, 34}, {20, 34}, {-242, -102}, {-111, -102},
      {20, -102}};
  private static final int GREETINGS = 7;

  private final RunState run;
  private final Shop shop;
  private final SoulCount souls;
  private final List<Sprite> cardSprites = new ArrayList<>();
  private final List<Text> cardTexts = new ArrayList<>();
  private final List<Object[]> cardInfo = new ArrayList<>();
  private final List<IconSlot> ruleSlots = new ArrayList<>();
  private final List<IconSlot> toolSlots = new ArrayList<>();
  private final UiButton reroll;
  private final UiButton level;

  public ShopStage(RunState run) {
    this(run, run.openShop());
  }

  static Supplier<ShopStage> enter(RunState run) {
    Shop shop = run.openShop();
    RunSave.save(run, shop);
    return () -> new ShopStage(run, shop);
  }

  ShopStage(RunState run, Shop shop) {
    super();
    boneyard.game.Music.play(boneyard.game.Music.STUDIO);
    this.run = run;
    this.shop = shop;
    this.background.setStyle(BoardStyle.STUDIO);
    this.fx.relicAura(BoardStyle.ofRelic(run.relic()));
    // the bone artist herself: portrait, name and a greeting (a different one each visit), on a dark
    // plaque so they read over the busy studio behind them
    String title = I18n.t("shop.title");
    String greeting = "\"" + I18n.t("shop.greet." + new java.util.Random().nextInt(GREETINGS)) + "\"";
    String next = I18n.t("shop.next", run.hall(), I18n.t("table.kind." + nextKind()));
    double textW = Math.max(boneyard.game.ui.TextWrap.layout(title, Style.TEXT_BIG, 0).width(),
        Math.max(boneyard.game.ui.TextWrap.width(greeting), boneyard.game.ui.TextWrap.width(next)));
    double right = Math.min(-238 + textW + 10, 140);   // never under the sidebar (rx - 84)
    this.add(new Panel("panel_dark", (-318 + right) / 2, 140, right + 318, 76));
    Sprite portrait = new Sprite();
    portrait.addCostume("artist", Assets.portrait("bone_artist"));
    portrait.setPosition(-279, 142);
    portrait.disableHitbox();
    this.add(portrait);
    this.add(new Label(title, -238, 156, Style.TEXT_BIG, Style.BRASS_LIGHT, TextAlign.LEFT, 0).withShadow());
    this.add(new Label(greeting, -238, 132, Style.TEXT, Style.BONE, TextAlign.LEFT, 0).withShadow());
    this.add(new Label(next, -238, 114, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0).withShadow());

    double rx = 230;
    this.add(new Panel(rx, 0, 168, 344));
    this.souls = new SoulCount(rx, 148, Style.TEXT_BIG).fitWidth(148);
    this.add(this.souls);
    this.add(new Label(I18n.t("table.rules"), rx, 119, Style.TEXT, Style.BRASS_LIGHT));
    for (int i = 0; i < run.ruleSlots(); i++) {
      final int index = i;
      double sx = rx - 38 + (i % 3) * 38;
      IconSlot slot = new IconSlot(this.tooltip, sx, i < 3 ? 89 : 53);
      slot.setAction(() -> this.sell(index));
      this.ruleSlots.add(slot);
      this.add(slot);
    }
    // the boss relic: its own slot, it cannot be sold
    IconSlot relic = new IconSlot(this.tooltip, rx + 38, 53);
    HouseRule held = run.relic();
    relic.setIcon(held == null ? null : Assets.rule(held.id()));
    relic.setTier(held == null ? 0 : held.tier());
    relic.setInfo(held == null ? I18n.t("relic.slot") : I18n.t("relic.kind") + ": " + Names.rule(held),
        held == null ? I18n.t("relic.slot.tip") : Names.ruleDesc(held));
    relic.setTransparency(held == null ? 60 : 0);
    this.add(relic);
    this.add(new Label(I18n.t("shop.sellhint"), rx, 24, Style.TEXT, Style.MUTED));
    this.add(new Label(I18n.t("table.tools"), rx, 0, Style.TEXT, Style.BRASS_LIGHT));
    for (int i = 0; i < RunState.TOOL_SLOTS; i++) {
      IconSlot slot = new IconSlot(this.tooltip, rx - 19 + i * 38, -25);
      this.toolSlots.add(slot);
      this.add(slot);
    }
    // her services: level a pattern, reroll the counter, look into the bag (thinning the bag is the
    // saw's job, a tool she sells like the others)
    this.level = new UiButton(I18n.t("shop.level"), rx, -57, 158, 22, "button_blue", this::openLevels);
    this.level.withTooltip(this.tooltip, I18n.t("shop.level"), I18n.t("shop.level.tip"));
    this.reroll = new UiButton("", rx, -81, 158, 22, "button_blue", this::reroll);
    this.reroll.withTooltip(this.tooltip, I18n.t("shop.reroll"), I18n.t("shop.reroll.tip"));
    this.add(this.level);
    this.add(this.reroll);
    this.add(new UiButton(I18n.t("button.bag"), rx, -105, 158, 22, "button_blue", () ->
        BagOverlay.show(this, this.openOverlay(BagOverlay.WIDTH, BagOverlay.HEIGHT), run, null, null,
            this::closeOverlay)));
    this.add(new UiButton(I18n.t("shop.leave"), rx, -156, 158, 26, "button_green", this::leave));
    this.refresh();
  }

  private String nextKind() {
    return switch (this.run.step()) {
      case FIRST -> "SECOND";
      case SECOND -> "BOSS";
      case BOSS -> "FIRST";
    };
  }

  private void leave() {
    this.run.advance();
    if (this.run.event() != null) {
      // something waits on the way
      RunSave.save(this.run, RunSave.Phase.EVENT);
      this.go(() -> new EventStage(this.run));
    } else {
      RunSave.save(this.run, RunSave.Phase.CHOICE);
      this.go(() -> new TableChoiceStage(this.run));
    }
  }

  private void reroll() {
    if (this.shop.reroll()) {
      this.save();
      Sfx.play(this, Sfx.SHUFFLE, 80);
      this.refresh();
    } else {
      Sfx.play(this, Sfx.DENY, 60);
    }
  }

  private void sell(int index) {
    if (!Input.isRight() || index >= this.run.rules().size()) {
      return;
    }
    this.shop.sellRule(this.run.rules().get(index));
    this.save();
    Sfx.play(this, Sfx.COIN, 90);
    this.refresh();
  }

  private static final double LEVEL_TOP = 90;
  private static final double LEVEL_ROW = 24;

  /** A window with every pattern: its level and value now, and a button to level it up. */
  void openLevels() {
    Overlay o = this.openOverlay(500, 300);
    o.title(I18n.t("shop.level.title"), 120, Style.BRASS_LIGHT);
    double y = LEVEL_TOP;
    for (Pattern p : Pattern.values()) {
      o.add(new Label(Names.pattern(p), -230, y, Style.TEXT, Style.BONE, TextAlign.LEFT, 0));
      o.add(new Label(Names.patternValue(p, this.run.levels()), 90, y, Style.TEXT, Style.BRASS, TextAlign.RIGHT, 0)
          .fitWidth(200));
      UiButton up = o.add(new UiButton("", 172, y, 120, 20, "button_green", () -> {
        if (this.shop.levelUp(p)) {
          this.save();
          Sfx.play(this, Sfx.BUY, 90);
          this.refresh();
          this.openLevels();
        } else {
          Sfx.play(this, Sfx.DENY, 60);
        }
      }));
      up.setPrice(I18n.t("shop.level.buy"), this.shop.levelPrice(p));
      up.setEnabled(this.shop.canLevelUp(p));
      o.hint(-130, y, 220, 22, Names.pattern(p), I18n.t("pattern." + p.name() + ".desc"));
      y -= LEVEL_ROW;
    }
    o.button(I18n.t("button.close"), 0, -134, 120, this::closeOverlay);
  }

  private void buy(ShopItem item, double x, double y) {
    if (item instanceof ShopItem.EnchantItem e) {
      this.chooseStone(e, x, y);
      return;
    }
    if (!this.shop.buy(item)) {
      Sfx.play(this, Sfx.DENY, 60);
      return;
    }
    this.save();
    this.bought(x, y);
    if (item instanceof ShopItem.RuleItem r) {
      Session.profile.seenRules.add(r.rule().id());
    }
    this.refresh();
  }

  /** An enchantment: the bag opens and the player picks the stone she works it into. */
  private void chooseStone(ShopItem.EnchantItem item, double x, double y) {
    if (!this.shop.canBuy(item)) {
      Sfx.play(this, Sfx.DENY, 60);
      return;
    }
    String title = I18n.t("bag.pick.enchant", Names.inlay(item.inlay()));
    BagOverlay.show(this, this.openOverlay(BagOverlay.WIDTH, BagOverlay.HEIGHT), this.run, null, title, stone -> {
      if (this.shop.enchant(item, stone)) {
        this.save();
        this.closeOverlay();
        this.bought(x, y);
        Sfx.play(this, Sfx.GLASS, 70);
        this.refresh();
      } else {
        Sfx.play(this, Sfx.DENY, 60);
      }
    }, this::closeOverlay);
  }

  /** For the tour: opens the stone choice of the first enchantment on offer. */
  void openFirstEnchantment() {
    for (ShopItem item : this.shop.items()) {
      if (item instanceof ShopItem.EnchantItem e) {
        this.chooseStone(e, 0, 0);
        return;
      }
    }
  }

  private void bought(double x, double y) {
    Sfx.play(this, Sfx.BUY, 100);
    this.fx.sparks(x, y, Style.SOULS, 30);
    this.background.pulse(0.6);
  }

  // ---- drawing ---------------------------------------------------------------------------

  private void refresh() {
    this.souls.setValue(this.run.souls());
    this.reroll.setPrice(I18n.t("shop.reroll.buy"), this.shop.rerollPrice());
    this.reroll.setEnabled(this.run.souls() >= this.shop.rerollPrice());
    List<HouseRule> rules = this.run.rules();
    for (int i = 0; i < this.ruleSlots.size(); i++) {
      IconSlot slot = this.ruleSlots.get(i);
      if (i < rules.size()) {
        HouseRule r = rules.get(i);
        slot.setIcon(Assets.rule(r.id()));
        slot.setRarity(r.rarity());
        slot.setTier(r.tier());
        slot.setInfo(Names.rule(r), I18n.t("rarity." + r.rarity().name()) + "\n" + Names.ruleDesc(r) + "\n"
            + I18n.t("shop.sell", Shop.sellPrice(r)), RarityLook.color(r.rarity()));
      } else {
        slot.setIcon(null);
        slot.setRarity(null);
        slot.setTier(0);
        slot.setInfo(null, null);
      }
    }
    List<ToolType> tools = this.run.tools();
    for (int i = 0; i < this.toolSlots.size(); i++) {
      IconSlot slot = this.toolSlots.get(i);
      if (i < tools.size()) {
        slot.setIcon(Assets.tool(tools.get(i).id()));
        slot.setInfo(Names.tool(tools.get(i)), Names.toolDesc(tools.get(i)));
      } else {
        slot.setIcon(null);
        slot.setInfo(null, null);
      }
    }
    this.drawCards();
  }

  private void drawCards() {
    for (Sprite s : this.cardSprites) {
      s.remove();
    }
    for (Text t : this.cardTexts) {
      t.remove();
    }
    this.cardSprites.clear();
    this.cardTexts.clear();
    this.cardInfo.clear();
    List<ShopItem> spots = this.shop.spots();
    for (ShopItem item : spots) {
      // what Ossa shows is discovered, for the collection
      if (item instanceof ShopItem.RuleItem r) {
        Session.profile.seenRules.add(r.rule().id());
      } else if (item instanceof ShopItem.ToolItem t) {
        Session.profile.seenTools.add(t.tool().id());
      }
    }
    for (int i = 0; i < spots.size() && i < CARD_SPOTS.length; i++) {
      if (spots.get(i) == null) {
        // sold: an empty spot until the next reroll
        this.sprite(new Panel("panel_dark", CARD_SPOTS[i][0], CARD_SPOTS[i][1], CARD_W, CARD_H));
        this.text(new Label(I18n.t("shop.sold"), CARD_SPOTS[i][0], CARD_SPOTS[i][1], Style.TEXT, Style.MUTED));
      } else {
        this.drawCard(spots.get(i), CARD_SPOTS[i][0], CARD_SPOTS[i][1]);
        int spot = i;
        boolean held = this.shop.isHeld(i);
        this.sprite(new LockToggle(this.tooltip, CARD_SPOTS[i][0] + 45, CARD_SPOTS[i][1] + 28, held,
            I18n.t(held ? "shop.hold.on" : "shop.hold.off"), I18n.t("shop.hold.tip"), () -> {
              this.shop.toggleHold(spot);
              this.save();
              Sfx.play(this, Sfx.PICK, 60);
              this.drawCards();
            }));
      }
    }
  }

  private void save() {
    RunSave.save(this.run, this.shop);
  }

  private <T extends Sprite> T sprite(T s) {
    this.cardSprites.add(s);
    this.add(s);
    return s;
  }

  private <T extends Text> T text(T t) {
    this.cardTexts.add(t);
    this.add(t);
    return t;
  }

  private void drawCard(ShopItem item, double x, double y) {
    // a charm's card is rimmed in its rarity's colour; the other goods keep the brass rim
    this.sprite(new Panel(item instanceof ShopItem.RuleItem r ? RarityLook.card(r.rule().rarity()) : "card", x, y,
        CARD_W, CARD_H));
    String kind;
    String name;
    String desc;
    switch (item) {
      case ShopItem.RuleItem r -> {
        HouseRule into = this.run.mergeTarget(r.rule());
        kind = into != null ? I18n.t("shop.kind.merge", Names.tier(into.tier() + 1)) : I18n.t("shop.kind.rule");
        name = Names.rule(r.rule());
        // the rarity first, painted in its colour (see the tooltip below), then what a merge would do
        desc = I18n.t("rarity." + r.rule().rarity().name()) + "\n"
            + (into != null ? I18n.t("shop.merge", Names.tier(into.tier() + 1)) + "\n" : "")
            + Names.ruleDesc(r.rule());
        RarityLook.shine(this.icon(Assets.rule(r.rule().id()), x, y + 22), r.rule().rarity());
      }
      case ShopItem.ToolItem t -> {
        kind = I18n.t("shop.kind.tool");
        name = Names.tool(t.tool());
        desc = Names.toolDesc(t.tool());
        this.icon(Assets.tool(t.tool().id()), x, y + 22);
      }
      case ShopItem.StoneItem s -> {
        kind = I18n.t("shop.kind.stone");
        name = Names.stoneTitle(s.stone());
        desc = Names.stoneBody(s.stone());
        StoneSprite sprite = new StoneSprite(s.stone(), this.run.bagType().theme);
        sprite.jumpTo(x, y + 22);
        sprite.setDirection(0);   // lying flat, the low end on the left, like the other pictures
        sprite.disableHitbox();
        this.sprite(sprite);
      }
      case ShopItem.BookletItem b -> {
        kind = I18n.t("shop.kind.booklet");
        name = Names.pattern(b.pattern());
        int lv = this.run.levels().get(b.pattern());
        desc = I18n.t("shop.booklet.desc", lv, lv + 1) + "\n" + Names.patternDesc(b.pattern());
        this.sprite(new Panel("panel_dark", x, y + 22, 48, 30));
        this.text(new Label(I18n.t("shop.booklet.lv", lv + 1), x, y + 22, Style.TEXT, Style.BRASS_LIGHT));
      }
      case ShopItem.EnchantItem e -> {
        kind = I18n.t("shop.kind.enchant");
        name = Names.inlay(e.inlay());
        desc = Names.inlayDesc(e.inlay()) + "\n" + I18n.t("shop.enchant.desc");
        // a sample stone shows the material the stone shader paints for it
        Stone sample = new Stone(-1, 3, 5);
        sample.setInlay(e.inlay());
        StoneSprite sprite = new StoneSprite(sample, this.run.bagType().theme);
        sprite.jumpTo(x, y + 22);
        sprite.setDirection(0);   // lying flat, the low end on the left, like the other pictures
        sprite.disableHitbox();
        this.sprite(sprite);
      }
      case ShopItem.CellItem c -> {
        kind = I18n.t("shop.kind.cell");
        name = Names.cell(c.cell());
        desc = Names.cellDesc(c.cell()) + "\n" + I18n.t("shop.cell.desc");
        this.icon(Assets.cell(c.cell()), x, y + 22);
      }
    }
    boolean merges = item instanceof ShopItem.RuleItem r && this.run.mergeTarget(r.rule()) != null;
    this.text(new Label(kind, x, y + 49, Style.TEXT, merges ? Style.SOULS : Style.MUTED).fitWidth(CARD_W - 24));
    // the whole width inside the card's border: long one-word names (Schlangenaugen) must not break
    this.text(new Label(name, x, y - 6, Style.TEXT, Style.BONE, TextAlign.CENTER, CARD_W - 12));
    UiButton buy = new UiButton("", x, y - 48, 104, 22, "button_green",
        () -> this.buy(item, x, y));
    buy.setPrice(I18n.t(item instanceof ShopItem.EnchantItem ? "shop.enchant.buy" : "shop.buy"), item.price());
    buy.setEnabled(this.shop.canBuy(item));
    if (!this.shop.canBuy(item)) {
      buy.withTooltip(this.tooltip, I18n.t("shop.cannot"), item.price() > this.run.souls() ? I18n.t("shop.nosouls")
          : I18n.t("shop.noslot"));
    }
    this.sprite(buy);
    this.cardInfo.add(new Object[] {x, y + 10, name, desc,
        item instanceof ShopItem.RuleItem r ? RarityLook.color(r.rule().rarity()) : null});
  }

  private Sprite icon(String path, double x, double y) {
    Sprite icon = new Sprite();
    icon.addCostume("icon", path);
    icon.setPosition(x, y);
    icon.disableHitbox();
    this.sprite(icon);
    return icon;
  }

  @Override
  protected void tick() {
    if (this.isOverlayOpen()) {
      return;
    }
    for (Object[] c : this.cardInfo) {
      // the upper part of the card: the buy button has its own tooltip
      this.tooltip.requestIn((double) c[0], (double) c[1], CARD_W, CARD_H - 40, (String) c[2], (String) c[3],
          (org.openpatch.scratch.Color) c[4]);
    }
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    this.escapeToPause(key, this.run, () -> new ShopStage(this.run, this.shop));
  }
}
