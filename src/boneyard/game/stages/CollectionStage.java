package boneyard.game.stages;

import boneyard.core.content.BagType;
import boneyard.core.content.Boss;
import boneyard.core.content.Bosses;
import boneyard.core.content.GraveEvent;
import boneyard.core.content.HouseRule;
import boneyard.core.content.HouseRules;
import boneyard.core.content.Stake;
import boneyard.core.content.ToolType;
import boneyard.core.content.relics.Relics;
import boneyard.core.run.SeedCode;
import boneyard.game.Assets;
import boneyard.game.Clipboard;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.Profile;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.steam.Achievements;
import boneyard.game.ui.IconSlot;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.UiButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;

/**
 * Everything the boneyard holds, and how much of it the player has found: charms, relics,
 * bosses, tools, bags, events and achievements, each as a page of icons. What was not met yet is a
 * question mark; what is still locked says which achievement opens it. The last page is the
 * history of the latest runs, with their seeds to play them again.
 */
public class CollectionStage extends BaseStage {

  private static final String[] TABS = {"rules", "relics", "bosses", "tools", "bags", "events", "achievements",
      "history"};
  private static final double TOP = 90;
  private static final int PER_ROW = 11;
  private static final double STEP = 46;
  private static final int HISTORY_ROWS = 10;

  private final List<Sprite> sprites = new ArrayList<>();
  private final List<Text> texts = new ArrayList<>();
  private final List<UiButton> tabButtons = new ArrayList<>();
  private final List<Object[]> hovers = new ArrayList<>();
  private final Label count;
  private int tab;
  private int page;

  public CollectionStage() {
    super();
    boneyard.game.Music.play(boneyard.game.Music.TITLE);
    this.add(new Panel(0, -2, 624, 350));
    this.add(new Label(I18n.t("collection.title"), -296, 158, Style.TEXT_BIG, Style.BRASS_LIGHT, TextAlign.LEFT, 0));
    this.count = new Label("", 296, 158, Style.TEXT, Style.MUTED, TextAlign.RIGHT, 0);
    this.add(this.count);
    // the tabs, each as wide as its name, centred together
    double[] widths = new double[TABS.length];
    double total = 0;
    for (int i = 0; i < TABS.length; i++) {
      widths[i] = boneyard.game.ui.TextWrap.width(I18n.t("collection.tab." + TABS[i])) + 14;
      total += widths[i] + 4;
    }
    double left = -total / 2;
    for (int i = 0; i < TABS.length; i++) {
      final int index = i;
      UiButton b = new UiButton(I18n.t("collection.tab." + TABS[i]), Math.round(left + widths[i] / 2), 126, widths[i],
          20, "button_blue", () -> this.show(index));
      left += widths[i] + 4;
      this.tabButtons.add(b);
      this.add(b);
    }
    this.add(new UiButton(I18n.t("over.title"), 0, -158, 120, 22, "button_green", () -> this.go(TitleStage::new)));
    this.show(0);
  }

  private void show(int tab) {
    this.tab = tab;
    this.page = 0;
    this.redraw();
  }

  private void redraw() {
    this.sprites.forEach(Sprite::remove);
    this.texts.forEach(Text::remove);
    this.sprites.clear();
    this.texts.clear();
    this.hovers.clear();
    for (int i = 0; i < this.tabButtons.size(); i++) {
      this.tabButtons.get(i).setEnabled(i != this.tab);
    }
    Profile p = Session.profile;
    switch (TABS[this.tab]) {
      case "rules" -> {
        List<HouseRule> all = HouseRules.all();
        int found = 0;
        for (int i = 0; i < all.size(); i++) {
          HouseRule r = all.get(i);
          boolean seen = p.seenRules.contains(r.id());
          found += seen ? 1 : 0;
          IconSlot slot = this.entry(i, "rule:" + r.id(), seen, Assets.rule(r.id()), Names.rule(r),
              I18n.t("rarity." + r.rarity().name()) + "\n" + Names.ruleDesc(r));
          if (seen) {
            slot.setRarity(r.rarity());
            slot.setInfo(Names.rule(r), I18n.t("rarity." + r.rarity().name()) + "\n" + Names.ruleDesc(r)
                + (Session.profile.isLocked("rule:" + r.id()) ? "\n\n" + Names.lockReason("rule:" + r.id()) : ""),
                boneyard.game.ui.RarityLook.color(r.rarity()));
          }
        }
        this.counted(found, all.size());
      }
      case "relics" -> {
        List<HouseRule> all = Relics.all();
        int found = 0;
        for (int i = 0; i < all.size(); i++) {
          HouseRule r = all.get(i);
          boolean seen = p.seenRelics.contains(r.id());
          found += seen ? 1 : 0;
          String boss = I18n.t("boss." + Relics.bossOf(r.id()) + ".name");
          IconSlot slot = this.entry(i, null, seen, Assets.rule(r.id()), Names.rule(r),
              I18n.t("collection.relic.of", boss) + "\n" + Names.ruleDesc(r));
          slot.setRarity(seen ? r.rarity() : null);
        }
        this.counted(found, all.size());
      }
      case "bosses" -> {
        List<Boss> all = new ArrayList<>(Bosses.regular());
        all.add(Bosses.create("king"));
        int found = 0;
        for (int i = 0; i < all.size(); i++) {
          Boss b = all.get(i);
          boolean seen = p.seenBosses.contains(b.id());
          found += seen ? 1 : 0;
          IconSlot slot = this.entry(i, "boss:" + b.id(), seen, Assets.boss(b.id()), Names.boss(b), Names.bossDesc(b));
          slot.setSize(50);
        }
        this.counted(found, all.size());
      }
      case "tools" -> {
        ToolType[] all = ToolType.values();
        int found = 0;
        for (int i = 0; i < all.length; i++) {
          boolean seen = p.seenTools.contains(all[i].id());
          found += seen ? 1 : 0;
          this.entry(i, "tool:" + all[i].id(), seen, Assets.tool(all[i].id()), Names.tool(all[i]),
              Names.toolDesc(all[i]));
        }
        this.counted(found, all.length);
      }
      case "bags" -> this.drawBags();
      case "events" -> {
        GraveEvent[] all = GraveEvent.values();
        int found = 0;
        for (int i = 0; i < all.length; i++) {
          boolean seen = p.seenEvents.contains(all[i].id());
          found += seen ? 1 : 0;
          IconSlot slot = this.entry(i, null, seen, Assets.event(all[i].id()), Names.event(all[i]),
              I18n.t("event." + all[i].id() + ".text"));
          slot.setSize(50);
        }
        this.counted(found, all.length);
      }
      case "achievements" -> this.drawAchievements();
      default -> this.drawHistory();
    }
  }

  private void counted(int found, int total) {
    this.count.showText(I18n.t("collection.found", found, total));
  }

  /** One icon of a page: its picture if met, a question mark if not, and why it is locked. */
  private IconSlot entry(int index, String contentId, boolean seen, String icon, String name, String desc) {
    double x = -STEP * (PER_ROW - 1) / 2.0 + (index % PER_ROW) * STEP;
    double y = TOP - (index / PER_ROW) * STEP;
    IconSlot slot = new IconSlot(this.tooltip, x, y);
    boolean locked = contentId != null && Session.profile.isLocked(contentId);
    if (seen) {
      slot.setIcon(icon);
      slot.setInfo(name, desc + (locked ? "\n\n" + Names.lockReason(contentId) : ""));
    } else {
      slot.setIcon(Assets.ui("unknown"));
      slot.setTransparency(locked ? 70 : 40);
      slot.setInfo(I18n.t(locked ? "collection.locked" : "collection.unseen"),
          locked ? Names.lockReason(contentId) : I18n.t("collection.unseen.tip"));
    }
    this.sprite(slot);
    return slot;
  }

  private void drawBags() {
    BagType[] bags = BagType.values();
    int open = 0;
    for (int i = 0; i < bags.length; i++) {
      BagType bag = bags[i];
      boolean unlocked = Session.profile.isUnlocked(bag);
      open += unlocked ? 1 : 0;
      double x = (i % 4 - 1.5) * 150;
      double y = i < 4 ? 70 : -60;
      for (int k = 0; k < 2; k++) {
        Sprite stone = new Sprite();
        stone.addCostume("s", Assets.stone(bag.theme, k == 0 ? 2 : 5, k == 0 ? 4 : 6));
        stone.setPosition(x - 12 + k * 24, y + 20);
        stone.getShaders().add("stone", Assets.SHADER_STONE);
        stone.disableHitbox();
        stone.setTransparency(unlocked ? 0 : 70);
        this.sprite(stone);
      }
      this.text(new Label(I18n.t("bag." + bag.id() + ".name"), x, y - 14, Style.TEXT, unlocked ? Style.BONE : Style.MUTED));
      int won = Session.profile.deepestWon(bag);
      String line = !unlocked ? I18n.t("bags.locked.short")
          : won >= 0 ? I18n.t("bags.won.short", won)
          : I18n.t("collection.bag.open", Session.profile.deepestOpen(bag).depth());
      this.text(new Label(line, x, y - 32, Style.TEXT, won >= 0 ? Style.SOULS : Style.MUTED).fitWidth(140));
      int hall = Profile.unlockHall(bag);
      String tip = unlocked ? I18n.t("bag." + bag.id() + ".desc")
          : hall > 0 ? I18n.t("bags.locked", hall) : Names.lockReason("bag:" + bag.id());
      this.hover(x, y, 140, 100, I18n.t("bag." + bag.id() + ".name"), tip);
    }
    this.count.showText(I18n.t("collection.found", open, bags.length) + "  ·  "
        + I18n.t("collection.depths", Stake.THE_DEEP.depth()));
  }

  private void drawAchievements() {
    String[] all = Achievements.ALL;
    int got = 0;
    for (int i = 0; i < all.length; i++) {
      boolean has = Session.profile.achievements.contains(all[i]);
      got += has ? 1 : 0;
      double x = i < (all.length + 1) / 2 ? -290 : 10;
      double y = TOP + 4 - (i % ((all.length + 1) / 2)) * 19;
      String unlocks = String.join(", ", boneyard.core.content.Unlocks.unlockedBy(all[i]).stream()
          .map(Names::content).toList());
      this.text(new Label(ellipsize((has ? "+ " : "- ") + I18n.t("ach." + all[i] + ".name"), 150), x, y, Style.TEXT,
          has ? Style.BRASS_LIGHT : Style.MUTED, TextAlign.LEFT, 0));
      this.text(new Label(unlocks.isEmpty() ? "" : ellipsize(I18n.t("collection.opens", unlocks), 126), x + 280, y,
          Style.TEXT, has ? Style.SOULS : Style.MUTED, TextAlign.RIGHT, 0));
      this.hover(x + 140, y, 280, 18, I18n.t("ach." + all[i] + ".name"),
          I18n.t("ach." + all[i] + ".desc") + (unlocks.isEmpty() ? "" : "\n" + I18n.t("collection.opens", unlocks)));
    }
    this.counted(got, all.length);
  }

  private void drawHistory() {
    List<Profile.RunRecord> history = Session.profile.history;
    int pages = Math.max(1, (history.size() + HISTORY_ROWS - 1) / HISTORY_ROWS);
    this.count.showText(I18n.t("collection.runs", Session.profile.runsStarted, Session.profile.runsWon));
    if (history.isEmpty()) {
      this.text(new Label(I18n.t("collection.history.empty"), 0, 40, Style.TEXT, Style.MUTED));
      return;
    }
    String[] heads = {"history.date", "history.bag", "history.depth", "history.crypt", "history.best", "history.seed"};
    double[] cols = {-290, -200, -110, -50, 10, 110};
    for (int c = 0; c < heads.length; c++) {
      this.text(new Label(I18n.t(heads[c]), cols[c], TOP, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0));
    }
    for (int i = 0; i < HISTORY_ROWS; i++) {
      int index = this.page * HISTORY_ROWS + i;
      if (index >= history.size()) {
        break;
      }
      Profile.RunRecord r = history.get(index);
      double y = TOP - 22 - i * 21;
      String seed = SeedCode.format(r.seed());
      String crypt = r.hall() + (r.won() ? " +" : "");
      this.text(new Label(r.date().substring(5) + (r.daily() ? " *" : ""), cols[0], y, Style.TEXT, Style.BONE,
          TextAlign.LEFT, 0));
      this.text(new Label(I18n.t("bag." + r.bag() + ".name"), cols[1], y, Style.TEXT, Style.BONE, TextAlign.LEFT, 0));
      this.text(new Label(Integer.toString(r.depth()), cols[2], y, Style.TEXT, Style.BONE, TextAlign.LEFT, 0));
      this.text(new Label(crypt, cols[3], y, Style.TEXT, r.won() ? Style.SOULS : Style.BONE, TextAlign.LEFT, 0));
      this.text(new Label(Style.number(r.best()), cols[4], y, Style.TEXT, Style.BRASS, TextAlign.LEFT, 0));
      this.text(new Label(seed, cols[5], y, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0));
      UiButton copy = new UiButton(I18n.t("seed.copy.short"), 0, y, 52, 18, "button_blue", () -> {
        Clipboard.copy(seed);
        Sfx.play(this, Sfx.PICK, 60);
      });
      copy.setPosition(296 - copy.getWidth() / 2, y);   // grows to the left, inside the panel's frame
      this.sprite(copy);
    }
    this.text(new Label(I18n.t("history.legend"), -290, -138, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0));
    if (pages > 1) {
      this.sprite(new UiButton("<", 200, -128, 24, 20, "button_blue", () -> this.turn(-1, pages)));
      this.text(new Label((this.page + 1) + " / " + pages, 240, -138, Style.TEXT, Style.MUTED));
      this.sprite(new UiButton(">", 280, -128, 24, 20, "button_blue", () -> this.turn(1, pages)));
    }
  }

  /** @return the text, cut with "..." so it fits the width */
  private static String ellipsize(String text, double width) {
    if (boneyard.game.ui.TextWrap.width(text) <= width) {
      return text;
    }
    String cut = text;
    while (cut.length() > 1 && boneyard.game.ui.TextWrap.width(cut + "...") > width) {
      cut = cut.substring(0, cut.length() - 1);
    }
    return cut.strip() + "...";
  }

  private void turn(int by, int pages) {
    this.page = Math.floorMod(this.page + by, pages);
    this.redraw();
  }

  private <T extends Sprite> T sprite(T s) {
    this.sprites.add(s);
    this.add(s);
    return s;
  }

  private <T extends Text> T text(T t) {
    this.texts.add(t);
    this.add(t);
    return t;
  }

  /** A rectangle that shows a tooltip under the pointer, until the page changes. */
  private void hover(double x, double y, double w, double h, String title, String body) {
    this.hovers.add(new Object[] {x, y, w, h, title, body});
  }

  @Override
  protected void tick() {
    for (Object[] h : this.hovers) {
      this.tooltip.requestIn((double) h[0], (double) h[1], (double) h[2], (double) h[3], (String) h[4], (String) h[5]);
    }
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    switch (key) {
      case ESCAPE -> this.go(TitleStage::new);
      case RIGHT -> this.show((this.tab + 1) % TABS.length);
      case LEFT -> this.show(Math.floorMod(this.tab - 1, TABS.length));
      default -> { }
    }
  }

  /** For the tour: shows a tab. */
  void showTab(String id) {
    this.show(java.util.Arrays.asList(TABS).indexOf(id));
  }

  static Set<String> tabs() {
    return Set.of(TABS);
  }
}
