package boneyard.game;

import boneyard.core.content.Boss;
import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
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

  /** @return the name, with the tier for relics and upgraded charms */
  public static String rule(HouseRule rule) {
    String name = I18n.t("rule." + rule.id() + ".name");
    return rule.tier() > 1 || rule.rarity() == Rarity.RELIC ? name + " " + tier(rule.tier()) : name;
  }

  /** @return a tier as a Roman numeral, I to IV */
  public static String tier(int tier) {
    return switch (tier) {
      case 1 -> "I";
      case 2 -> "II";
      case 3 -> "III";
      default -> "IV";
    };
  }

  /**
   * @return the rule's description with the numbers of its tier; a tier may have its own text
   *     ({@code rule.<id>.desc.<tier>})
   */
  public static String ruleDesc(HouseRule rule) {
    Object[] state = rule.state();
    Object[] args = new Object[state.length];
    for (int i = 0; i < state.length; i++) {
      // decimals the way the language writes them: 1.5 or 1,5
      args[i] = state[i] instanceof Double d ? fine(d) : state[i];
    }
    String own = "rule." + rule.id() + ".desc." + rule.tier();
    return I18n.t(I18n.has(own) ? own : "rule." + rule.id() + ".desc", args);
  }

  /** @return a charm's number with up to three decimals, no trailing zeros: "1.35", "0.005" (German "1,35") */
  public static String fine(double value) {
    String text = new java.math.BigDecimal(value).setScale(3, java.math.RoundingMode.HALF_UP).stripTrailingZeros()
        .toPlainString();
    return "de".equals(I18n.language()) ? text.replace('.', ',') : text;
  }

  /** @return "2" or "1.5" (in German "1,5") */
  public static String decimal(double value) {
    String text = Style.mult(value);
    return "de".equals(I18n.language()) ? text.replace('.', ',') : text;
  }

  /** @return "Depth 3: Restless dead" */
  public static String stake(boneyard.core.content.Stake stake) {
    return I18n.t("stake.title", stake.depth(), I18n.t("stake." + stake.id() + ".name"));
  }

  /** @return the burden a depth adds to the ones above it */
  public static String stakeDesc(boneyard.core.content.Stake stake) {
    return I18n.t("stake." + stake.id() + ".desc");
  }

  /** @return all burdens of a depth, one per line */
  public static String stakeAll(boneyard.core.content.Stake stake) {
    StringBuilder b = new StringBuilder();
    for (boneyard.core.content.Stake s : boneyard.core.content.Stake.values()) {
      if (s.depth() > 0 && stake.has(s)) {
        b.append(b.isEmpty() ? "" : "\n").append(stakeDesc(s));
      }
    }
    return b.isEmpty() ? stakeDesc(stake) : b.toString();
  }

  public static String event(boneyard.core.content.GraveEvent e) {
    return I18n.t("event." + e.id() + ".name");
  }

  /** @return what a content id ("rule:x", "tool:x", "boss:x", "bag:x") is called */
  public static String content(String contentId) {
    String kind = contentId.substring(0, contentId.indexOf(':'));
    String id = contentId.substring(kind.length() + 1);
    return switch (kind) {
      case "rule" -> I18n.t("rule." + id + ".name");
      case "tool" -> I18n.t("tool." + id + ".name");
      case "boss" -> I18n.t("boss." + id + ".name");
      case "bag" -> I18n.t("bag." + id + ".name");
      default -> id;
    };
  }

  /** @return "Unlocked by: Fives, three plays in a row" for content that waits for an achievement */
  public static String lockReason(String contentId) {
    String ach = boneyard.core.content.Unlocks.needs(contentId);
    return ach == null ? "" : I18n.t("locked.by", I18n.t("ach." + ach + ".name"), I18n.t("ach." + ach + ".desc"));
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
