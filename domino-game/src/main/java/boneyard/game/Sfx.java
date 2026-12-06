package boneyard.game;

import org.openpatch.scratch.Stage;

/**
 * Sound effects. Most are Kenney's CC0 sounds that ship inside Scratch for Java, addressed by
 * name. The scoring sounds are our own, synthesized by {@code tools/build_sfx.py} into
 * {@code assets/sfx/}: they are tuned to one scale, so a combo climbs it note by note. Every stage
 * registers them once with {@link #register(Stage)}.
 */
public final class Sfx {

  public static final String CLACK = "impactWood_light_002";
  public static final String CLACK2 = "impactPlate_light_001";
  public static final String PICK = "impactWood_light_000";
  public static final String TICK = "impactGeneric_light_001";
  public static final String MULT = "impactPlate_medium_000";
  public static final String TIMES = "impactMetal_medium_001";
  public static final String COIN = "handleCoins";
  public static final String GLASS = "impactGlass_light_001";
  public static final String BELL = "impactBell_heavy_001";
  public static final String CLICK = "bookPlace1";
  public static final String HOVER = "impactGeneric_light_000";
  public static final String DENY = "impactPunch_medium_000";
  public static final String KNOCK = "impactWood_heavy_001";
  public static final String SHUFFLE = "cloth2";
  public static final String BUY = "handleCoins2";
  public static final String PAGE = "bookFlip2";
  public static final String WALL = "impactMining_001";

  /** The result of a play lands; big: the play beat the score line on its own. */
  public static final String TOTAL = "total";
  public static final String TOTAL_BIG = "total_big";
  /** Soul fire catches around the points and Mult. */
  public static final String FIRE = "fire";
  /** The score line is crossed. */
  public static final String CROSSED = "crossed";
  /** A rotten stone crumbles to dust. */
  public static final String CRUMBLE = "crumble";

  private static final int NOTES = 14;
  private static final int XMULT = 6;
  private static final int TICKS = 8;
  private static final String[] OWN = {TOTAL, TOTAL_BIG, FIRE, CROSSED, CRUMBLE};

  private static final String[] ALL = {CLACK, CLACK2, PICK, TICK, MULT, TIMES, COIN, GLASS, BELL, CLICK, HOVER,
      DENY, KNOCK, SHUFFLE, BUY, PAGE, WALL};

  private Sfx() {}

  public static void register(Stage stage) {
    for (String name : ALL) {
      stage.addSound(name, name);
    }
    for (String name : OWN) {
      stage.addSound(name, own(name));
    }
    for (int i = 0; i < NOTES; i++) {
      stage.addSound(bone(i), own(bone(i)));
      stage.addSound(mult(i), own(mult(i)));
    }
    for (int i = 0; i < XMULT; i++) {
      stage.addSound(xmult(i), own(xmult(i)));
    }
    for (int i = 0; i < TICKS; i++) {
      stage.addSound(tick(i), own(tick(i)));
    }
  }

  private static String own(String name) {
    return "assets/sfx/" + name + ".ogg";
  }

  /** @return the bone xylophone note for the n-th step of a combo (points); it climbs, then stays */
  public static String bone(int step) {
    return "bone_" + Math.max(0, Math.min(NOTES - 1, step));
  }

  /** @return the glass bell for the n-th step of a combo (+ Mult) */
  public static String mult(int step) {
    return "mult_" + Math.max(0, Math.min(NOTES - 1, step));
  }

  /** @return the deep bell for the n-th x Mult of a play */
  public static String xmult(int count) {
    return "xmult_" + Math.max(0, Math.min(XMULT - 1, count));
  }

  /** @return a tick of the score counting up, higher as it goes */
  public static String tick(int index) {
    return "tick_" + Math.max(0, Math.min(TICKS - 1, index));
  }

  /** Plays a sound; several copies of the same sound may overlap. */
  public static void play(Stage stage, String name) {
    play(stage, name, 100);
  }

  public static void play(Stage stage, String name, double volume) {
    if (stage != null) {
      stage.playSoundCopy(name, volume);
    }
  }
}
