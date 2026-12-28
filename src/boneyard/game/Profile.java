package boneyard.game;

import boneyard.core.content.BagType;
import boneyard.core.content.Stake;
import boneyard.core.content.Unlocks;
import boneyard.core.run.RunState;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.openpatch.scratch.save.SaveData;

/**
 * Progress that outlives a run: unlocked bags and depths, achievements, records, what was
 * discovered (for the collection), the last runs and the daily digs. Kept as JSON save data next
 * to the settings: in Codebude in the project's saves folder, on the desktop in the user's data
 * folder. With Steam the achievements are also mirrored to Steam.
 */
public final class Profile {

  /** How many runs the history keeps. */
  public static final int HISTORY = 30;

  /**
   * One finished run, for the history. Public fields: the save format writes them as JSON; the
   * accessor methods keep the record's reading at the call sites.
   */
  public static class RunRecord {

    /** The day it ended (ISO). */
    public String date = "";
    /** The bag id. */
    public String bag = "";
    /** The stake's depth. */
    public int depth;
    /** The crypt reached. */
    public int hall;
    /** Whether the King was beaten. */
    public boolean won;
    /** The best single play. */
    public long best;
    /** The seed, to play it again. */
    public long seed;
    /** Whether it was a daily dig. */
    public boolean daily;

    public RunRecord() {}

    public RunRecord(String date, String bag, int depth, int hall, boolean won, long best, long seed, boolean daily) {
      this.date = date;
      this.bag = bag;
      this.depth = depth;
      this.hall = hall;
      this.won = won;
      this.best = best;
      this.seed = seed;
      this.daily = daily;
    }

    public String date() {
      return this.date;
    }

    public String bag() {
      return this.bag;
    }

    public int depth() {
      return this.depth;
    }

    public int hall() {
      return this.hall;
    }

    public boolean won() {
      return this.won;
    }

    public long best() {
      return this.best;
    }

    public long seed() {
      return this.seed;
    }

    public boolean daily() {
      return this.daily;
    }
  }

  /** Set by the debug tour: nothing it does is saved. Transient: not part of the save data. */
  public transient boolean readOnly;
  public int bestHall;
  public long bestPlay;
  public int runsStarted;
  public int runsWon;
  public Set<String> achievements = new TreeSet<>();
  public Set<String> seenRules = new TreeSet<>();
  public Set<String> seenRelics = new TreeSet<>();
  public Set<String> seenBosses = new TreeSet<>();
  public Set<String> seenTools = new TreeSet<>();
  public Set<String> seenEvents = new TreeSet<>();
  /** bag id: the deepest depth open for it (0: only the surface) */
  public Map<String, Integer> depthOpen = new TreeMap<>();
  /** bag id: the deepest depth won with it */
  public Map<String, Integer> depthWon = new TreeMap<>();
  /** the latest runs, newest first */
  public List<RunRecord> history = new ArrayList<>();
  /** date: the best daily dig of that day */
  public Map<String, RunRecord> dailies = new TreeMap<>();

  private static SaveData<Profile> saves() {
    // fresh on every call: tests point the system property scratch4j.saveDataRoot at a temp folder
    return new SaveData<>("boneyard.game", "profile", Profile.class);
  }

  public static Profile load() {
    Profile profile;
    try {
      profile = saves().loadOrDefault(Profile::new);
    } catch (IOException e) {
      System.err.println("Could not read the profile, starting an empty one: " + e.getMessage());
      profile = new Profile();
    }
    profile.sorted();
    return profile;
  }

  /** Reading gives plain lists and maps; the game keeps them sorted as before. */
  private void sorted() {
    this.achievements = new TreeSet<>(this.achievements);
    this.seenRules = new TreeSet<>(this.seenRules);
    this.seenRelics = new TreeSet<>(this.seenRelics);
    this.seenBosses = new TreeSet<>(this.seenBosses);
    this.seenTools = new TreeSet<>(this.seenTools);
    this.seenEvents = new TreeSet<>(this.seenEvents);
    this.depthOpen = new TreeMap<>(this.depthOpen);
    this.depthWon = new TreeMap<>(this.depthWon);
    this.dailies = new TreeMap<>(this.dailies);
  }

  public void save() {
    if (this.readOnly) {
      return;
    }
    try {
      saves().save(this);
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
