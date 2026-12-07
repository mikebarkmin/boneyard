package boneyard.game.steam;

import boneyard.core.model.Inlay;
import boneyard.core.run.RunState;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableState;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreResult;
import boneyard.game.Profile;
import java.util.ArrayList;
import java.util.List;

/**
 * The achievements, checked at the moments they can happen. Each one is stored in the profile
 * and sent to Steam. Their names and descriptions are in the message files
 * ({@code ach.<id>.name}). Many of them unlock content (see {@link boneyard.core.content.Unlocks}):
 * playing a build once opens its growing charm, so later runs find more.
 */
public final class Achievements {

  public static final String[] ALL = {"first_table", "first_boss", "hall_4", "run_won", "big_play", "huge_play",
      "lock", "blank_wall", "domino", "full_rules", "matador", "rich",
      // the ones that unlock the build charms, bags and bosses
      "fives_streak", "spinner", "chain", "enchanted_5", "thin_bag", "clean_boss",
      // depths, relics, events, the daily dig, endless
      "relic", "events_5", "depth_4", "depth_8", "daily", "endless_12"};

  private final Profile profile;
  private final SteamService steam;
  /** Achievements earned since the last {@link #takeFresh()}: the end screen lists them. */
  private final List<String> fresh = new ArrayList<>();
  private TableState table;
  private int fivesStreak;
  private boolean broken;

  public Achievements(Profile profile, SteamService steam) {
    this.profile = profile;
    this.steam = steam;
  }

  private void unlock(String id) {
    if (this.profile.achievements.add(id)) {
      this.fresh.add(id);
      this.steam.unlock(id);
      this.profile.save();
    }
  }

  /** @return the achievements earned since the last call, and forgets them */
  public List<String> takeFresh() {
    List<String> result = List.copyOf(this.fresh);
    this.fresh.clear();
    return result;
  }

  /** A new run: what it earns starts a fresh list. */
  public void runStarted() {
    this.fresh.clear();
  }

  public void afterPlay(TableState table, ScoreResult result) {
    if (table != this.table) {
      this.table = table;
      this.fivesStreak = 0;
      this.broken = false;
    }
    if (result.steps().stream().anyMatch(s -> s.source().equals("joint.BROKEN"))) {
      this.broken = true;
    }
    this.fivesStreak = result.triggered().contains(Pattern.FIVES) ? this.fivesStreak + 1 : 0;
    if (this.fivesStreak >= 3) {
      this.unlock("fives_streak");
    }
    if (result.total() >= 10_000) {
      this.unlock("big_play");
    }
    if (result.total() >= 100_000) {
      this.unlock("huge_play");
    }
    if (result.triggered().contains(Pattern.LOCK)) {
      this.unlock("lock");
    }
    if (result.triggered().contains(Pattern.BLANK_WALL)) {
      this.unlock("blank_wall");
    }
    if (result.triggered().contains(Pattern.DOMINO)) {
      this.unlock("domino");
    }
    if (result.triggered().contains(Pattern.MATADOR)) {
      this.unlock("matador");
    }
    if (result.triggered().contains(Pattern.SPINNER)) {
      this.unlock("spinner");
    }
    if (result.triggered().contains(Pattern.CHAIN)) {
      this.unlock("chain");
    }
    if (table.run().souls() >= 50) {
      this.unlock("rich");
    }
  }

  public void afterTable(RunState run, TableState table) {
    if (!table.isWon()) {
      return;
    }
    this.unlock("first_table");
    if (table.offer().kind() == TableKind.BOSS) {
      this.unlock("first_boss");
      if (run.hall() >= 4) {
        this.unlock("hall_4");
      }
      if (!(table == this.table && this.broken)) {
        this.unlock("clean_boss");
      }
    }
    if (run.rules().size() >= RunState.RULE_SLOTS) {
      this.unlock("full_rules");
    }
    if (run.bag().stream().filter(s -> s.inlay() != Inlay.NONE).count() >= 5) {
      this.unlock("enchanted_5");
    }
    if (run.bag().size() <= 20) {
      this.unlock("thin_bag");
    }
    if (run.hall() >= 12) {
      this.unlock("endless_12");
    }
  }

  public void relicTaken() {
    this.unlock("relic");
  }

  public void eventMet() {
    if (this.profile.seenEvents.size() >= 5) {
      this.unlock("events_5");
    }
  }

  public void runWon(RunState run) {
    this.unlock("run_won");
    if (run.stake().depth() >= 4) {
      this.unlock("depth_4");
    }
    if (run.stake().isDeepest()) {
      this.unlock("depth_8");
    }
  }

  public void dailyFinished() {
    this.unlock("daily");
  }
}
