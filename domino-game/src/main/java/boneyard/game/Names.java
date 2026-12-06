package boneyard.game;

import boneyard.core.content.Boss;
import boneyard.core.content.HouseRule;
import boneyard.core.content.TableModifier;
import boneyard.core.content.ToolType;
import boneyard.core.model.CellType;
import boneyard.core.model.Inlay;
import boneyard.core.model.Restriction;
import boneyard.core.model.Stone;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.PatternLevels;

/** Turns game objects into translated names and descriptions. */
public final class Names {

  private Names() {}

  public static String rule(HouseRule rule) {
    return I18n.t("rule." + rule.id() + ".name");
  }

  /** @return the rule's description; a charm that grows shows how strong it is now */
  public static String ruleDesc(HouseRule rule) {
    Object[] state = rule.state();
    Object[] args = new Object[state.length];
    for (int i = 0; i < state.length; i++) {
      // decimals the way the language writes them: 1.5 or 1,5
      args[i] = state[i] instanceof Double d ? decimal(d) : state[i];
    }
    return I18n.t("rule." + rule.id() + ".desc", args);
  }

  /** @return "2" or "1.5" (in German "1,5") */
  public static String decimal(double value) {
    String text = Style.mult(value);
    return "de".equals(I18n.language()) ? text.replace('.', ',') : text;
  }

  public static String boss(Boss boss) {
    return I18n.t("boss." + boss.id() + ".name");
  }

  public static String bossDesc(Boss boss) {
    return I18n.t("boss." + boss.id() + ".desc");
  }

  public static String tool(ToolType tool) {
    return I18n.t("tool." + tool.id() + ".name");
  }

  public static String toolDesc(ToolType tool) {
    return I18n.t("tool." + tool.id() + ".desc");
  }

  public static String pattern(Pattern p) {
    return I18n.t("pattern." + p.name() + ".name");
  }

  public static String patternDesc(Pattern p) {
    return I18n.t("pattern." + p.name() + ".desc");
  }

  /** @return e.g. "Lv 2: 30 points, +3 Mult" */
  public static String patternValue(Pattern p, PatternLevels levels) {
    int lv = levels.get(p);
    String points = p == Pattern.FIVES ? I18n.t("pattern.fives.points", lv + 1) : Integer.toString(p.points(lv, 0));
    return I18n.t("pattern.value", lv, points, p.mult(lv));
  }

  public static String cell(CellType type) {
    return I18n.t("cell." + type.name() + ".name");
  }

  public static String cellDesc(CellType type) {
    return I18n.t("cell." + type.name() + ".desc");
  }

  public static String restriction(Restriction r) {
    return I18n.t("restrict." + r.name());
  }

  public static String inlay(Inlay inlay) {
    return I18n.t("inlay." + inlay.name() + ".name");
  }

  public static String inlayDesc(Inlay inlay) {
    return I18n.t("inlay." + inlay.name() + ".desc");
  }

  public static String modifier(TableModifier m) {
    return I18n.t("mod." + m.id() + ".name");
  }

  public static String modifierDesc(TableModifier m) {
    return I18n.t("mod." + m.id() + ".desc");
  }

  /** @return "[3|5]" plus its extras, for tooltips */
  public static String stoneTitle(Stone s) {
    String title = half(s.top(), s.ghostTop()) + " | " + half(s.bottom(), s.ghostBottom());
    if (s.inlay() != Inlay.NONE) {
      title += "  ·  " + inlay(s.inlay());
    }
    return title;
  }

  /** @return a half's number, or the numbers it may count: "3", or "3-4" with a ghost pip */
  private static String half(int pips, int ghosts) {
    return ghosts == 0 ? Integer.toString(pips) : pips + "-" + (pips + ghosts);
  }

  public static String stoneBody(Stone s) {
    StringBuilder b = new StringBuilder(I18n.t("stone.pips", s.pips()));
    if (s.hasGhosts()) {
      b.append("\n").append(I18n.t("stone.ghost"));
    }
    if (s.bonus() > 0) {
      b.append("\n").append(I18n.t("stone.bonus", s.bonus()));
    }
    if (s.inlay() != Inlay.NONE) {
      b.append("\n").append(inlayDesc(s.inlay()));
    }
    return b.toString();
  }
}
