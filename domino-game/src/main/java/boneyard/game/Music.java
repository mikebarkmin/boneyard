package boneyard.game;

import org.openpatch.scratch.Window;

/**
 * The music: one looping track per kind of screen (tools/build_music.py), crossfaded when the
 * screen changes. All tracks are in A minor, the key of the scoring sounds.
 */
public final class Music {

  /** The title, the bag choice, the how-to, the settings and the end of a run. */
  public static final String TITLE = "title";
  /** The crypt choice and a normal plot. */
  public static final String CRYPT = "crypt";
  /** Ossa's studio. */
  public static final String STUDIO = "studio";
  /** A boss plot. */
  public static final String BOSS = "boss";

  private static final double FADE = 1.5;

  private Music() {}

  /** Plays a track; the one playing already plays on. */
  public static void play(String track) {
    try {
      Window.getInstance().playMusic("assets/music/" + track + ".ogg", FADE);
    } catch (RuntimeException e) {
      // no window (tests, tools): no music
    }
  }
}
