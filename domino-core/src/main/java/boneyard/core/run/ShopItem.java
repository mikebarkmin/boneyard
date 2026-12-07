package boneyard.core.run;

import boneyard.core.content.HouseRule;
import boneyard.core.content.ToolType;
import boneyard.core.model.CellType;
import boneyard.core.model.Inlay;
import boneyard.core.model.Stone;
import boneyard.core.scoring.Pattern;
import java.io.Serializable;

/**
 * Something for sale in the shop, the bone artist's studio. The game shows house rules as charms
 * and pattern booklets as flash sheets (a tattooist's design sheets); the code keeps the plain names.
 */
public sealed interface ShopItem extends Serializable {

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
}
