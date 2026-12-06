package boneyard.game;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Progress that outlives a run: unlocked bags, achievements and records. Stored next to the
 * settings. With Steam this is also mirrored to Steam achievements.
 */
public final class Profile {

  public int bestHall;
  public long bestPlay;
  public int runsStarted;
  public int runsWon;
  public final Set<String> achievements = new TreeSet<>();
  public final Set<String> seenRules = new TreeSet<>();

  private static Path file() {
    return Settings.folder().resolve("profile.properties");
  }

  public static Profile load() {
    Profile profile = new Profile();
    if (!Files.exists(file())) {
      return profile;
    }
    Properties p = new Properties();
    try (Reader r = Files.newBufferedReader(file())) {
      p.load(r);
    } catch (IOException e) {
      return profile;
    }
    profile.bestHall = Integer.parseInt(p.getProperty("bestHall", "0"));
    profile.bestPlay = Long.parseLong(p.getProperty("bestPlay", "0"));
    profile.runsStarted = Integer.parseInt(p.getProperty("runsStarted", "0"));
    profile.runsWon = Integer.parseInt(p.getProperty("runsWon", "0"));
    for (String a : p.getProperty("achievements", "").split(",")) {
      if (!a.isBlank()) {
        profile.achievements.add(a);
      }
    }
    for (String r : p.getProperty("seenRules", "").split(",")) {
      if (!r.isBlank()) {
        profile.seenRules.add(r);
      }
    }
    return profile;
  }

  public void save() {
    Properties p = new Properties();
    p.setProperty("bestHall", Integer.toString(this.bestHall));
    p.setProperty("bestPlay", Long.toString(this.bestPlay));
    p.setProperty("runsStarted", Integer.toString(this.runsStarted));
    p.setProperty("runsWon", Integer.toString(this.runsWon));
    p.setProperty("achievements", String.join(",", this.achievements));
    p.setProperty("seenRules", String.join(",", this.seenRules));
    try {
      Files.createDirectories(Settings.folder());
      try (Writer w = Files.newBufferedWriter(file())) {
        p.store(w, "Boneyard profile");
      }
    } catch (IOException e) {
      System.err.println("Could not save profile: " + e.getMessage());
    }
  }

  /** Bags unlock as you get further: a reason to come back. */
  public boolean isUnlocked(boneyard.core.content.BagType bag) {
    return switch (bag) {
      case BONE, EBONY -> true;
      case GILDED -> this.bestHall >= 2;
      case MARROW -> this.bestHall >= 4;
      case GHOST -> this.bestHall >= 6;
    };
  }

  /** @return the hall that unlocks a bag */
  public static int unlockHall(boneyard.core.content.BagType bag) {
    return switch (bag) {
      case BONE, EBONY -> 0;
      case GILDED -> 2;
      case MARROW -> 4;
      case GHOST -> 6;
    };
  }
}
