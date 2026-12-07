package boneyard.game;

import boneyard.core.content.BagType;
import boneyard.core.content.Stake;
import boneyard.core.content.Unlocks;
import boneyard.core.run.RunState;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Progress that outlives a run: unlocked bags and depths, achievements, records, what was
 * discovered (for the collection), the last runs and the daily digs. Stored next to the settings.
 * With Steam the achievements are also mirrored to Steam.
 */
public final class Profile {

  /** How many runs the history keeps. */
  public static final int HISTORY = 30;

  /**
   * One finished run, for the history.
   *
   * @param date the day it ended (ISO)
   * @param bag the bag id
   * @param depth the stake's depth
   * @param hall the crypt reached
   * @param won whether the King was beaten
   * @param best the best single play
   * @param seed the seed, to play it again
   * @param daily whether it was a daily dig
   */
  public record RunRecord(String date, String bag, int depth, int hall, boolean won, long best, long seed,
      boolean daily) {

    String encode() {
      return String.join(";", this.date, this.bag, Integer.toString(this.depth), Integer.toString(this.hall),
          Boolean.toString(this.won), Long.toString(this.best), Long.toString(this.seed), Boolean.toString(this.daily));
    }

    static RunRecord decode(String text) {
      String[] p = text.split(";");
      return new RunRecord(p[0], p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]), Boolean.parseBoolean(p[4]),
          Long.parseLong(p[5]), Long.parseLong(p[6]), Boolean.parseBoolean(p[7]));
    }
  }

  /** Set by the debug tour: nothing it does is saved. */
  public boolean readOnly;
  public int bestHall;
  public long bestPlay;
  public int runsStarted;
  public int runsWon;
  public final Set<String> achievements = new TreeSet<>();
  public final Set<String> seenRules = new TreeSet<>();
  public final Set<String> seenRelics = new TreeSet<>();
  public final Set<String> seenBosses = new TreeSet<>();
  public final Set<String> seenTools = new TreeSet<>();
  public final Set<String> seenEvents = new TreeSet<>();
  /** bag id: the deepest depth open for it (0: only the surface) */
  public final Map<String, Integer> depthOpen = new TreeMap<>();
  /** bag id: the deepest depth won with it */
  public final Map<String, Integer> depthWon = new TreeMap<>();
  /** the latest runs, newest first */
  public final List<RunRecord> history = new ArrayList<>();
  /** date: the best daily dig of that day */
  public final Map<String, RunRecord> dailies = new TreeMap<>();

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
    try {
      profile.bestHall = Integer.parseInt(p.getProperty("bestHall", "0"));
      profile.bestPlay = Long.parseLong(p.getProperty("bestPlay", "0"));
      profile.runsStarted = Integer.parseInt(p.getProperty("runsStarted", "0"));
      profile.runsWon = Integer.parseInt(p.getProperty("runsWon", "0"));
      readSet(p, "achievements", profile.achievements);
      readSet(p, "seenRules", profile.seenRules);
      readSet(p, "seenRelics", profile.seenRelics);
      readSet(p, "seenBosses", profile.seenBosses);
      readSet(p, "seenTools", profile.seenTools);
      readSet(p, "seenEvents", profile.seenEvents);
      for (String key : p.stringPropertyNames()) {
        if (key.startsWith("depthOpen.")) {
          profile.depthOpen.put(key.substring(10), Integer.parseInt(p.getProperty(key)));
        } else if (key.startsWith("depthWon.")) {
          profile.depthWon.put(key.substring(9), Integer.parseInt(p.getProperty(key)));
        } else if (key.startsWith("daily.")) {
          profile.dailies.put(key.substring(6), RunRecord.decode(p.getProperty(key)));
        }
      }
      for (int i = 0; i < HISTORY; i++) {
        String line = p.getProperty("history." + i);
        if (line != null) {
          profile.history.add(RunRecord.decode(line));
        }
      }
    } catch (RuntimeException e) {
      System.err.println("Could not read all of the profile: " + e.getMessage());
    }
    return profile;
  }

  private static void readSet(Properties p, String key, Set<String> into) {
    for (String a : p.getProperty(key, "").split(",")) {
      if (!a.isBlank()) {
        into.add(a);
      }
    }
  }

  public void save() {
    if (this.readOnly) {
      return;
    }
    Properties p = new Properties();
    p.setProperty("bestHall", Integer.toString(this.bestHall));
    p.setProperty("bestPlay", Long.toString(this.bestPlay));
    p.setProperty("runsStarted", Integer.toString(this.runsStarted));
    p.setProperty("runsWon", Integer.toString(this.runsWon));
    p.setProperty("achievements", String.join(",", this.achievements));
    p.setProperty("seenRules", String.join(",", this.seenRules));
    p.setProperty("seenRelics", String.join(",", this.seenRelics));
    p.setProperty("seenBosses", String.join(",", this.seenBosses));
    p.setProperty("seenTools", String.join(",", this.seenTools));
    p.setProperty("seenEvents", String.join(",", this.seenEvents));
    this.depthOpen.forEach((bag, d) -> p.setProperty("depthOpen." + bag, Integer.toString(d)));
    this.depthWon.forEach((bag, d) -> p.setProperty("depthWon." + bag, Integer.toString(d)));
    this.dailies.forEach((date, r) -> p.setProperty("daily." + date, r.encode()));
    for (int i = 0; i < this.history.size(); i++) {
      p.setProperty("history." + i, this.history.get(i).encode());
    }
    try {
      Files.createDirectories(Settings.folder());
      try (Writer w = Files.newBufferedWriter(file())) {
        p.store(w, "Boneyard profile");
      }
    } catch (IOException e) {
      System.err.println("Could not save profile: " + e.getMessage());
    }
  }

  // ---- what is unlocked --------------------------------------------------------------------

  /**
   * Bags unlock as you get further: the first ones by the crypt reached, the later ones by an
   * achievement (see {@link Unlocks}).
   */
  public boolean isUnlocked(BagType bag) {
    String needs = Unlocks.needs("bag:" + bag.id());
    if (needs != null) {
      return this.achievements.contains(needs);
    }
    return this.bestHall >= unlockHall(bag);
  }

  /** @return the crypt that unlocks a bag (0 for those unlocked by an achievement or from the start) */
  public static int unlockHall(BagType bag) {
    return switch (bag) {
      case GILDED -> 2;
      case MARROW -> 4;
      case GHOST -> 6;
      default -> 0;
    };
  }

  /** @return the content ids still locked for this player */
  public Set<String> locked() {
    return Unlocks.locked(this.achievements);
  }

  public boolean isLocked(String contentId) {
    String needs = Unlocks.needs(contentId);
    return needs != null && !this.achievements.contains(needs);
  }

  /** @return the deepest depth this bag may dig to */
  public Stake deepestOpen(BagType bag) {
    return Stake.ofDepth(this.depthOpen.getOrDefault(bag.id(), 0));
  }

  /** @return the deepest depth won with this bag, or -1 */
  public int deepestWon(BagType bag) {
    return this.depthWon.getOrDefault(bag.id(), -1);
  }

  // ---- the end of a run --------------------------------------------------------------------

  /**
   * Records a run that ended or was won. A win opens the next depth for its bag (not in a daily
   * dig). A run that goes on in endless mode and ends later replaces its own entry.
   */
  public void recordRun(RunState run, LocalDate daily) {
    boolean won = run.isWon();
    String bag = run.bagType().id();
    int depth = run.stake().depth();
    if (won && daily == null) {
      this.depthWon.merge(bag, depth, Math::max);
      this.depthOpen.merge(bag, Math.min(Stake.THE_DEEP.depth(), depth + 1), Math::max);
    }
    RunRecord record = new RunRecord(LocalDate.now().toString(), bag, depth, run.hall(), won,
        run.stats().bestPlay(), run.seed(), daily != null);
    if (!this.history.isEmpty() && this.history.get(0).seed() == run.seed() && this.history.get(0).bag().equals(bag)) {
      this.history.set(0, record);
    } else {
      this.history.add(0, record);
    }
    while (this.history.size() > HISTORY) {
      this.history.remove(this.history.size() - 1);
    }
    if (daily != null) {
      RunRecord before = this.dailies.get(daily.toString());
      if (before == null || score(record) > score(before)) {
        this.dailies.put(daily.toString(), record);
      }
    }
    this.save();
  }

  /** @return how good a daily dig was: deeper is better, then the best play */
  private static double score(RunRecord r) {
    return r.hall() * 1e15 + r.best();
  }
}
