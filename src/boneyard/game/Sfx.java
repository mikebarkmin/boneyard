package boneyard.game;

import org.openpatch.scratch.Stage;

/**
 * Sound effects. The scoring sounds and the foley heard most (stones, buttons) are our own,
 * synthesized by {@code tools/build_sfx.py} into {@code assets/sfx/}: the scoring sounds are tuned
 * to one scale, so a combo climbs it note by note; the foley comes in a few takes that differ in
 * pitch and grain, and one is picked at random each time. The rest are Kenney's CC0 sounds that
 * ship inside Scratch for Java, addressed by name. Every play also varies its loudness a little, so
 * nothing heard often sounds machine-identical. Every stage registers them once with
 * {@link #register(Stage)}.
 */
public final class Sfx {

  /** Foley in {@link #TAKES} takes: the name is the stem, {@code clack} plays {@code clack_0..3}. */
  public static final String CLACK = "clack";
  public static final String CLACK2 = "place";
  public static final String PICK = "pick";
  public static final String TICK = "impactGeneric_light_001";
  public static final String MULT = "impactPlate_medium_000";
  public static final String TIMES = "impactMetal_medium_001";
  public static final String COIN = "handleCoins";
  public static final String GLASS = "impactGlass_light_001";
  public static final String BELL = "impactBell_heavy_001";
  public static final String CLICK = "click";
  public static final String HOVER = "hover";
  public static final String DENY = "deny";
  public static final String KNOCK = "knock";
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

  private static final String[] FOLEY = {CLACK, CLACK2, PICK, CLICK, HOVER, DENY, KNOCK};
  private static final int TAKES = 4;
  private static final String[] KENNEY = {TICK, MULT, TIMES, COIN, GLASS, BELL, SHUFFLE, BUY, PAGE, WALL};
  /** How much a play's loudness may differ from the asked one, up or down. */
  private static final double SPREAD = 0.12;
  private static final java.util.Random RANDOM = new java.util.Random();

  private Sfx() {}

  public static void register(Stage stage) {
    for (String name : KENNEY) {
      stage.addSound(name, name);
    }
    for (String name : FOLEY) {
      for (int i = 0; i < TAKES; i++) {
        stage.addSound(name + "_" + i, own(name + "_" + i));
      }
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
    if (stage == null) {
      return;
    }
    String take = isFoley(name) ? name + "_" + RANDOM.nextInt(TAKES) : name;
    // tuned notes keep a steadier level, so a combo's climb is still heard as one line
    double spread = name.startsWith("bone_") || name.startsWith("mult_") ? SPREAD / 2 : SPREAD;
    stage.playSoundCopy(take, volume * (1 + (RANDOM.nextDouble() * 2 - 1) * spread));
  }

  private static boolean isFoley(String name) {
    for (String f : FOLEY) {
      if (f.equals(name)) {
        return true;
      }
    }
    return false;
  }
}
