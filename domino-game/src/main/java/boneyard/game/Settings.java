package boneyard.game;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * The player's settings, stored as a small properties file in the user's home folder. The
 * accessibility switches (reduce motion, reduce flashing, screen shake) are read by every effect.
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

  public static Path folder() {
    return Path.of(System.getProperty("user.home"), ".boneyard");
  }

  private static Path file() {
    return folder().resolve("settings.properties");
  }

  public static Settings load() {
    Settings s = new Settings();
    Properties p = new Properties();
    if (Files.exists(file())) {
      try (Reader r = Files.newBufferedReader(file())) {
        p.load(r);
      } catch (IOException e) {
        return s;
      }
    } else {
      String lang = java.util.Locale.getDefault().getLanguage();
      s.language = lang.equals("de") ? "de" : "en";
      return s;
    }
    s.quality = Integer.parseInt(p.getProperty("quality", "2"));
    s.reduceMotion = Boolean.parseBoolean(p.getProperty("reduceMotion", "false"));
    s.reduceFlashing = Boolean.parseBoolean(p.getProperty("reduceFlashing", "false"));
    s.screenShake = Boolean.parseBoolean(p.getProperty("screenShake", "true"));
    s.fullScreen = Boolean.parseBoolean(p.getProperty("fullScreen", "false"));
    s.musicVolume = Double.parseDouble(p.getProperty("musicVolume", "60"));
    s.soundVolume = Double.parseDouble(p.getProperty("soundVolume", "80"));
    s.language = p.getProperty("language", "en");
    s.animationSpeed = Double.parseDouble(p.getProperty("animationSpeed", "1"));
    return s;
  }

  public void save() {
    Properties p = new Properties();
    p.setProperty("quality", Integer.toString(this.quality));
    p.setProperty("reduceMotion", Boolean.toString(this.reduceMotion));
    p.setProperty("reduceFlashing", Boolean.toString(this.reduceFlashing));
    p.setProperty("screenShake", Boolean.toString(this.screenShake));
    p.setProperty("fullScreen", Boolean.toString(this.fullScreen));
    p.setProperty("musicVolume", Double.toString(this.musicVolume));
    p.setProperty("soundVolume", Double.toString(this.soundVolume));
    p.setProperty("language", this.language);
    p.setProperty("animationSpeed", Double.toString(this.animationSpeed));
    try {
      Files.createDirectories(folder());
      try (Writer w = Files.newBufferedWriter(file())) {
        p.store(w, "Boneyard settings");
      }
    } catch (IOException e) {
      System.err.println("Could not save settings: " + e.getMessage());
    }
  }
}
