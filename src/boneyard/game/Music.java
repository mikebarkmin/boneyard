package boneyard.game;

import boneyard.core.content.Boss;
import org.openpatch.scratch.Window;

/**
 * The music: looping tracks for screens and bosses (tools/build_music.py), crossfaded when the
 * track changes. The themes share A minor with the scoring sounds.
 */
public final class Music {

  /** The title, the bag choice, the how-to, the settings and the end of a run. */
  public static final String TITLE = "title";
  /** The crypt choice and a normal plot. */
  public static final String CRYPT = "crypt";
  /** Ossa's studio. */
  public static final String STUDIO = "studio";
  private static final String BOSS = "boss";

  private static final double FADE = 1.5;

  private Music() {}

  /** Plays the current plot's music. The shared boss track covers bosses without a theme. */
  public static void playPlot(Boss boss) {
    if (boss == null) {
      play(CRYPT);
      return;
    }
    String theme = "boss_" + boss.id();
    play(Assets.exists(path(theme)) ? theme : BOSS);
  }

  /** The boss rages: its theme, two semitones up and faster (or the shared boss track's). */
  public static void playRage(Boss boss) {
    String theme = "boss_" + boss.id() + "_rage";
    play(Assets.exists(path(theme)) ? theme : BOSS + "_rage");
  }

  /** The boss's third stage (the King's true form): its final arrangement, or the rage one. */
  public static void playFinal(Boss boss) {
    String theme = "boss_" + boss.id() + "_final";
    if (Assets.exists(path(theme))) {
      play(theme);
    } else {
      playRage(boss);
    }
  }

  /** Plays a track; the one playing already plays on. */
  public static void play(String track) {
    try {
      Window.getInstance().playMusic(path(track), FADE);
    } catch (RuntimeException e) {
      // no window (tests, tools): no music
    }
  }

  private static String path(String track) {
    return "assets/music/" + track + ".ogg";
  }
}
