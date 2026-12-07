package boneyard.game.ui;

import boneyard.core.content.Rarity;
import boneyard.game.Assets;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Shader;
import org.openpatch.scratch.Sprite;

/**
 * How a charm's rarity shows: the rim of its card and a ring round its slot take the rarity's
 * colour (common grey, uncommon green, rare blue, epic purple, boss relic crimson), and rare and
 * epic charms and relics shine now and then. The pictures are drawn by {@code tools/build_assets.py}.
 */
public final class RarityLook {

  private static int shines;

  private RarityLook() {}

  /** @return the card costume for a charm of this rarity: {@code card_rare} ... */
  public static String card(Rarity rarity) {
    return "card_" + rarity.name().toLowerCase();
  }

  /** @return the picture of the ring round a slot holding a charm of this rarity */
  public static String ring(Rarity rarity) {
    return Assets.ui("ring_" + rarity.name().toLowerCase());
  }

  public static Color color(Rarity rarity) {
    return switch (rarity) {
      case COMMON -> new Color(199, 199, 214);
      case UNCOMMON -> new Color(143, 209, 158);
      case RARE -> new Color(143, 211, 255);
      case EPIC -> new Color(194, 138, 230);
      case RELIC -> new Color(255, 107, 107);
    };
  }

  /** Rare and epic charms and relics shine; the others do not. */
  public static boolean shines(Rarity rarity) {
    return rarity == Rarity.RARE || rarity == Rarity.EPIC || rarity == Rarity.RELIC;
  }

  /** Gives an icon the shine of its rarity, if it has one; a sprite without one is left alone. */
  public static void shine(Sprite icon, Rarity rarity) {
    if (!shines(rarity) || boneyard.game.Session.settings.quality == 0) {
      return;
    }
    Shader shader = icon.getShaders().add("shine", Assets.SHADER_SHINE);
    shader.set("shineColor", color(rarity));
    // icons side by side take turns instead of flashing together
    shader.set("offset", (shines++ * 0.37) % 1.0);
  }
}
