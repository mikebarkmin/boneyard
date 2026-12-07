package boneyard.game.stages;

import boneyard.core.content.HouseRule;
import boneyard.core.run.RunState;
import boneyard.core.run.ShopItem;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.RarityLook;
import boneyard.game.ui.UiButton;
import boneyard.core.content.Rarity;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;

/**
 * A big card for the "choose one of three" screens (keepsakes, relics): a kind, a picture, a name,
 * the description printed on the card, and a button. Unlike the shop the cards have room for the
 * whole text, since the choice is the only thing on the screen.
 */
final class ChoiceCards {

  static final double WIDTH = 198;
  static final double HEIGHT = 212;
  /** The distance between the middles of two cards. */
  static final double STEP = 206;

  private ChoiceCards() {}

  /**
   * @param kind the small heading ("Charm", "Relic")
   * @param icon the picture path, or null for a text badge
   * @param badge the text in place of a picture (a flash sheet's level), or null
   */
  private static void draw(BaseStage stage, double x, double y, double bottomInset, String kind, String icon,
      String badge, String name, String desc, String button, Runnable action) {
    draw(stage, x, y, bottomInset, null, kind, icon, badge, name, desc, button, action);
  }

  /** @param rarity a charm's or relic's rarity: its colour rims the card, a rare one shines; else null */
  private static void draw(BaseStage stage, double x, double y, double bottomInset, Rarity rarity, String kind,
      String icon, String badge, String name, String desc, String button, Runnable action) {
    stage.add(new Panel(rarity == null ? "card" : RarityLook.card(rarity), x, y + bottomInset / 2, WIDTH,
        HEIGHT - bottomInset));
    stage.add(new Label(kind, x, y + 90, Style.TEXT, Style.MUTED));
    if (icon != null) {
      Sprite s = new Sprite();
      s.addCostume("icon", icon);
      s.setPosition(x, y + 62);
      s.disableHitbox();
      if (rarity != null) {
        RarityLook.shine(s, rarity);
      }
      stage.add(s);
    } else if (badge != null) {
      stage.add(new Panel("panel_dark", x, y + 62, 60, 30));
      stage.add(new Label(badge, x, y + 62, Style.TEXT, Style.BRASS_LIGHT));
    }
    stage.add(new Label(name, x, y + 34, Style.TEXT, Style.BONE).fitWidth(WIDTH - 16));
    double descY = y + 16;
    if (rarity != null && rarity != Rarity.RELIC) {
      // a charm's rarity heads its description, in the rarity's colour
      stage.add(new Label(I18n.t("rarity." + rarity.name()), x, descY, Style.TEXT, RarityLook.color(rarity)));
      descY -= boneyard.game.ui.TextWrap.lineHeight();
    }
    stage.add(new Label(desc, x, descY, Style.TEXT, Style.MUTED, TextAlign.CENTER, WIDTH - 20));
    stage.add(new UiButton(button, x, y - 86 + bottomInset, 140, 24, "button_green", action));
  }

  /** Draws a keepsake: a charm, a tool or a flash sheet worth two levels. */
  static void keepsake(BaseStage stage, RunState run, ShopItem item, double x, double y, Runnable action) {
    switch (item) {
      case ShopItem.RuleItem r -> draw(stage, x, y, 0, r.rule().rarity(), I18n.t("shop.kind.rule"),
          Assets.rule(r.rule().id()), null,
          Names.rule(r.rule()), Names.ruleDesc(r.rule()),
          I18n.t("keepsake.take"), action);
      case ShopItem.ToolItem t -> draw(stage, x, y, 0, I18n.t("shop.kind.tool"), Assets.tool(t.tool().id()), null,
          Names.tool(t.tool()), Names.toolDesc(t.tool()), I18n.t("keepsake.take"), action);
      case ShopItem.BookletItem b -> {
        int lv = run.levels().get(b.pattern());
        draw(stage, x, y, 0, I18n.t("shop.kind.booklet"), null, I18n.t("shop.booklet.lv", lv + RunState.KEEPSAKE_LEVELS),
            Names.pattern(b.pattern()), I18n.t("keepsake.sheet", lv, lv + RunState.KEEPSAKE_LEVELS) + "\n"
                + Names.patternDesc(b.pattern()), I18n.t("keepsake.take"), action);
      }
      default -> throw new IllegalArgumentException("not a keepsake: " + item);
    }
  }

  /** Draws a boss relic. */
  static void relic(BaseStage stage, HouseRule relic, double x, double y, double bottomInset, String button,
      Runnable action) {
    draw(stage, x, y, bottomInset, relic.rarity(), I18n.t("relic.kind"), Assets.rule(relic.id()), null,
        Names.rule(relic),
        Names.ruleDesc(relic), button, action);
  }
}
