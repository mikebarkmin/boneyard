package boneyard.game;

import java.io.IOException;
import java.util.Locale;
import org.openpatch.scratch.save.SaveData;

/**
 * The player's settings, kept between games as JSON save data: in Codebude they land in the
 * project's saves folder, on the desktop in the user's data folder. The accessibility switches
 * (reduce motion, reduce flashing, screen shake) are read by every effect.
 */
public final class Settings {

  /** Effects quality: 0 low, 1 medium, 2 high. */
  public int quality = 2;
  public boolean reduceMotion;
  public boolean reduceFlashing;
  public boolean screenShake = true;
  public boolean fullScreen;
  public double musicVolume = 60;
  public double soundVolume = 80;
  public String language = "en";
  /** 1 = normal; higher plays score animations faster. */
  public double animationSpeed = 1;

  private static SaveData<Settings> saves() {
    // fresh on every call: tests point the system property scratch4j.saveDataRoot at a temp folder
    return new SaveData<>("boneyard.game", "settings", Settings.class);
  }

  public static Settings load() {
    try {
      return saves().loadOrDefault(Settings::defaults);
    } catch (IOException e) {
      System.err.println("Could not read the settings, using the defaults: " + e.getMessage());
      return defaults();
    }
  }

  /** The defaults: the system's language if there are texts for it, else English. */
  private static Settings defaults() {
    Settings settings = new Settings();
    String lang = Locale.getDefault().getLanguage();
    settings.language = lang.equals("de") ? "de" : "en";
    return settings;
  }

  public void save() {
    try {
      saves().save(this);
    } catch (IOException e) {
      System.err.println("Could not save settings: " + e.getMessage());
    }
  }
}
