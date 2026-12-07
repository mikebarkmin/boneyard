package boneyard.game;

import boneyard.core.run.RunState;
import boneyard.game.steam.Achievements;
import boneyard.game.steam.SteamService;

/**
 * What the whole game shares: settings, the profile, the Steam connection and the current run.
 * Stages are created and thrown away; this stays.
 */
public final class Session {

  public static Settings settings = new Settings();
  public static Profile profile = new Profile();
  public static SteamService steam = SteamService.none();
  public static Achievements achievements;
  public static RunState run;
  /** The day of the daily dig being played, or null for an ordinary run. */
  public static java.time.LocalDate daily;
  /** Debug tools (F1 to F3 on the table) for development builds. */
  public static boolean debug;

  private Session() {}
}
