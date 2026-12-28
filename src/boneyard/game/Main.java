package boneyard.game;

import boneyard.game.stages.TitleStage;
import boneyard.game.steam.Achievements;
import boneyard.game.steam.SteamService;
import org.openpatch.scratch.Window;

/**
 * Starts Boneyard: loads settings and the profile, opens a 640 x 360 pixel-art window and shows the title.
 *
 * <p>Run it with {@code mvn -q install && mvn -q exec:java}.
 */
public final class Main {

  private Main() {}

  public static void main(String[] args) {
    Session.settings = Settings.load();
    Session.profile = Profile.load();
    Session.steam = SteamService.load();
    Session.achievements = new Achievements(Session.profile, Session.steam);
    Session.debug = java.util.Arrays.asList(args).contains("--debug");
    I18n.setLanguage(Session.settings.language);
    // pixel art: no smoothing, whole-number scaling and the pixel font Jersey 10
    Window.useSmoothPixelArt();
    Window window = new Window(Style.WIDTH, Style.HEIGHT);
    // setFullScreen (the instance method) works on the desktop and in Codebude; the static
    // Window.useFullScreen() has no effect in Codebude's browser runtime
    if (Session.settings.fullScreen) {
      window.setFullScreen(true);
    }
    window.setSoundVolume(Session.settings.soundVolume);
    window.setMusicVolume(Session.settings.musicVolume);
    window.setStage(new TitleStage());
    if (java.util.Arrays.asList(args).contains("--tour")) {
      boneyard.game.stages.Tour.start();
    }
  }
}
