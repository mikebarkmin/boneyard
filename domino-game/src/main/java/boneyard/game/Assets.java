package boneyard.game;

import boneyard.core.model.CellType;
import boneyard.core.model.Restriction;
import boneyard.core.model.Stone;

/**
 * Paths of every asset. The files are on the class path under {@code assets/}; Scratch for Java
 * finds them there. They are plain pixel-art PNGs at their real size (see ART.md): to add a
 * picture, drop a file with the right name into the right folder. A missing icon shows
 * {@code ui/unknown.png}, so new content never needs art before it can be played.
 */
public final class Assets {

  public static final String SHADER_ROOM = "assets/shaders/room.frag";
  public static final String SHADER_STONE = "assets/shaders/stone.frag";
  public static final String SHADER_CELL = "assets/shaders/cell.frag";
  public static final String SHADER_POST = "assets/shaders/post.frag";
  public static final String SHADER_LOGO = "assets/shaders/logo.frag";
  public static final String SHADER_WIPE = "assets/shaders/wipe.frag";
  public static final String SHADER_SOULFIRE = "assets/shaders/soulfire.frag";
  public static final String SHADER_SHINE = "assets/shaders/shine.frag";

  private Assets() {}

  /** @return the picture of a stone with the smaller number on top */
  public static String stone(String theme, Stone stone) {
    return stone(theme, Math.min(stone.top(), stone.bottom()), Math.max(stone.top(), stone.bottom()));
  }

  public static String stone(String theme, int low, int high) {
    return "assets/stones/" + theme + "/" + low + "_" + high + ".png";
  }

  public static String stoneBack(String theme) {
    return "assets/stones/" + theme + "/back.png";
  }

  public static String cell(CellType type) {
    return "assets/cells/" + type.name().toLowerCase() + ".png";
  }

  public static String endMarker() {
    return "assets/cells/end.png";
  }

  public static String candidate() {
    return "assets/cells/candidate.png";
  }

  public static String fog() {
    return "assets/cells/fog.png";
  }

  public static String restriction(Restriction r) {
    return "assets/cells/restrict_" + r.name().toLowerCase() + ".png";
  }

  public static String ui(String name) {
    return "assets/ui/" + name + ".png";
  }

  /** 64 x 64 */
  public static String boss(String id) {
    return orUnknown("assets/bosses/" + id + ".png");
  }

  /** @return the boss in the third stage of its fight (the King's true form), or its raging one */
  public static String bossFinal(String id) {
    String path = "assets/bosses/" + id + "_final.png";
    return exists(path) ? path : bossRage(id);
  }

  /** @return the boss raging in the second half of its fight, or its usual portrait */
  public static String bossRage(String id) {
    String path = "assets/bosses/" + id + "_rage.png";
    return exists(path) ? path : boss(id);
  }

  /** 64 x 64: the bone artist and anyone else who talks to the player */
  public static String portrait(String id) {
    return orUnknown("assets/npc/" + id + ".png");
  }

  /** 32 x 32 */
  public static String rule(String id) {
    return orUnknown("assets/rules/" + id + ".png");
  }

  /** 64 x 64: the scene of an event met on the way */
  public static String event(String id) {
    return orUnknown("assets/events/" + id + ".png");
  }

  /** 32 x 32: the small pictures of the menus (depth, daily dig, collection) */
  public static String badge(String id) {
    return orUnknown("assets/badges/" + id + ".png");
  }

  /** 32 x 32 */
  public static String tool(String id) {
    return orUnknown("assets/tools/" + id + ".png");
  }

  private static String orUnknown(String path) {
    return exists(path) ? path : ui("unknown");
  }

  /** Generated art may be missing in a fresh checkout: the game then falls back to plain shapes. */
  public static boolean exists(String path) {
    return Assets.class.getClassLoader().getResource(path) != null;
  }
}
