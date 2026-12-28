package boneyard.core.run;

import boneyard.core.content.HouseRule;
import boneyard.core.content.ToolType;
import boneyard.core.model.CellType;
import boneyard.core.model.Inlay;
import boneyard.core.model.Stone;
import boneyard.core.scoring.Pattern;

/**
 * Something for sale in the shop, the bone artist's studio. The game shows house rules as charms
 * and pattern booklets as flash sheets (a tattooist's design sheets); the code keeps the plain names.
 */
public sealed interface ShopItem {

  int price();

  /** A house rule for a free slot. */
  record RuleItem(HouseRule rule, int price) implements ShopItem {}

  /** A new stone for the bag, maybe with an inlay. */
  record StoneItem(Stone stone, int price) implements ShopItem {}

  /** A single-use tool. */
  record ToolItem(ToolType tool, int price) implements ShopItem {}

  /**
   * An enchantment the bone artist works into a stone the player chooses from the bag: bought with
   * {@link Shop#enchant}, not {@link Shop#buy}, because it needs that stone.
   */
  record EnchantItem(Inlay inlay, int price) implements ShopItem {}

  /** Levels up a pattern (a flash sheet). */
  record BookletItem(Pattern pattern, int price) implements ShopItem {}

  /** A cell that appears on the grid of every following table. */
  record CellItem(CellType cell, int price) implements ShopItem {}

  /**
   * The offer in a save file. Public fields: the save format writes them as JSON. {@code kind} says
   * which payload field is set; {@code id} is the offer's identity in this save, so that the same
   * offer (a held one appears twice) is rebuilt as one instance.
   */
  static final class Saved {
    public int id;
    public String kind;
    public int price;
    public HouseRule.Saved rule;
    public Stone.Saved stone;
    public ToolType tool;
    public Inlay inlay;
    public Pattern pattern;
    public CellType cell;
  }

  /** @return this offer as save data; {@code ids} gives every offer one id per save */
  static Saved save(ShopItem item, SaveIds ids) {
    Saved saved = new Saved();
    saved.id = ids.id(item);
    saved.price = item.price();
    switch (item) {
      case RuleItem r -> {
        saved.kind = "rule";
        saved.rule = r.rule().save();
      }
      case StoneItem s -> {
        saved.kind = "stone";
        saved.stone = s.stone().save();
      }
      case ToolItem t -> {
        saved.kind = "tool";
        saved.tool = t.tool();
      }
      case EnchantItem e -> {
        saved.kind = "enchant";
        saved.inlay = e.inlay();
      }
      case BookletItem b -> {
        saved.kind = "booklet";
        saved.pattern = b.pattern();
      }
      case CellItem c -> {
        saved.kind = "cell";
        saved.cell = c.cell();
      }
    }
    return saved;
  }

  /** Rebuilds an offer from its save data; {@code restore} keeps stones and offers shared. */
  static ShopItem restore(Saved saved, Restore restore) {
    return switch (saved.kind) {
      case "rule" -> new RuleItem(RunState.restoreRule(saved.rule), saved.price);
      case "stone" -> new StoneItem(restore.stone(saved.stone), saved.price);
      case "tool" -> new ToolItem(saved.tool, saved.price);
      case "enchant" -> new EnchantItem(saved.inlay, saved.price);
      case "booklet" -> new BookletItem(saved.pattern, saved.price);
      case "cell" -> new CellItem(saved.cell, saved.price);
      default -> throw new IllegalArgumentException("Unknown shop item kind: " + saved.kind);
    };
  }
}
