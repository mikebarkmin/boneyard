package boneyard.game.view;

import boneyard.core.content.Boss;
import boneyard.game.Assets;
import org.openpatch.scratch.Color;

/**
 * Where a table is played: the ground of the cells, what stands on walls, the fence around the
 * board, the scene behind it and its weather. Ordinary tables are played in the graveyard
 * ({@code yard}); every boss brings its own place, named after the boss.
 *
 * <p>A style is just a folder of pictures, {@code assets/boards/<id>/} (see ART.md). A file the
 * folder does not have is taken from the yard, so a new style can start with a single picture.
 *
 * @param id      the folder name
 * @param weather what the room shader draws over the scene, one of the {@code WEATHER_} numbers
 * @param tint    the colour the room shifts to
 * @param tintAmount how strongly, 0..1
 */
public record BoardStyle(String id, int weather, Color tint, double tintAmount) {

  public static final int WEATHER_NONE = 0;
  public static final int WEATHER_MIST = 1;
  public static final int WEATHER_DUST = 2;
  public static final int WEATHER_SNOW = 3;
  public static final int WEATHER_EMBERS = 4;
  public static final int WEATHER_RAYS = 5;
  public static final int WEATHER_GLINTS = 6;
  public static final int WEATHER_SMOKE = 7;
  public static final int WEATHER_ROYAL = 8;
  public static final int WEATHER_RUBBLE = 9;

  /** The graveyard: every table without a boss. */
  public static final BoardStyle YARD = new BoardStyle("yard", WEATHER_MIST, new Color(255, 255, 255), 0);

  /** The bone artist's studio, where the shop is: it only has its own scene. */
  public static final BoardStyle STUDIO = new BoardStyle("studio", WEATHER_DUST, new Color(255, 220, 160), 0.3);

  /** @return the look of a boss relic: the place of the boss it came from, or null without one */
  public static BoardStyle ofRelic(boneyard.core.content.HouseRule relic) {
    if (relic == null) {
      return null;
    }
    String boss = boneyard.core.content.relics.Relics.bossOf(relic.id());
    return boss == null ? null : of(boneyard.core.content.Bosses.create(boss));
  }

  /** @return the place of a table: the boss's own, or the graveyard */
  public static BoardStyle of(Boss boss) {
    if (boss == null) {
      return YARD;
    }
    String id = boss.id();
    return switch (id) {
      case "mason" -> new BoardStyle(id, WEATHER_DUST, new Color(255, 210, 150), 0.4);
      case "accountant" -> new BoardStyle(id, WEATHER_DUST, new Color(200, 255, 180), 0.4);
      case "matador" -> new BoardStyle(id, WEATHER_EMBERS, new Color(255, 110, 80), 0.8);
      case "purist" -> new BoardStyle(id, WEATHER_RAYS, new Color(220, 235, 255), 0.5);
      case "frost" -> new BoardStyle(id, WEATHER_SNOW, new Color(150, 205, 255), 0.9);
      case "hoarder" -> new BoardStyle(id, WEATHER_GLINTS, new Color(255, 200, 90), 0.7);
      case "mirror" -> new BoardStyle(id, WEATHER_GLINTS, new Color(190, 160, 255), 0.7);
      case "gambler" -> new BoardStyle(id, WEATHER_SMOKE, new Color(170, 255, 170), 0.4);
      case "collapse" -> new BoardStyle(id, WEATHER_RUBBLE, new Color(220, 190, 160), 0.6);
      case "king" -> new BoardStyle(id, WEATHER_ROYAL, new Color(200, 120, 255), 0.9);
      default -> new BoardStyle(id, WEATHER_MIST, new Color(200, 170, 255), 0.8);
    };
  }

  /** @return one of the four ground pictures (20 x 20) */
  public String ground(int variant) {
    return this.file("ground_" + variant + ".png");
  }

  /** @return the i18n key of what stands on a wall cell here (a tombstone in the yard, …) */
  public String wallKey() {
    return "wall." + this.id;
  }

  /** @return what stands on a wall cell (20 x 20) */
  public String wall() {
    return this.file("wall.png");
  }

  /** @return the fence around the board, a 16 x 16 nine-slice with a 4 px border */
  public String frame() {
    return this.file("frame.png");
  }

  /** @return the scene (320 x 180, shown at 2x), or null to let the shader draw plain felt */
  public String background() {
    String path = this.file("bg.png");
    return Assets.exists(path) ? path : null;
  }

  private String file(String name) {
    String own = "assets/boards/" + this.id + "/" + name;
    return Assets.exists(own) ? own : "assets/boards/" + YARD.id + "/" + name;
  }
}
