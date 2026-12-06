package boneyard.game.steam;

import boneyard.core.run.RunState;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableState;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreResult;
import boneyard.game.Profile;

/**
 * The achievements, checked at the moments they can happen. Each one is stored in the profile
 * and sent to Steam. Their names and descriptions are in the message files
 * ({@code ach.<id>.name}).
 */
public final class Achievements {

  public static final String[] ALL = {"first_table", "first_boss", "hall_4", "run_won", "big_play", "huge_play",
      "lock", "blank_wall", "domino", "full_rules", "matador", "rich"};

  private final Profile profile;
  private final SteamService steam;

  public Achievements(Profile profile, SteamService steam) {
    this.profile = profile;
    this.steam = steam;
  }

  private void unlock(String id) {
    if (this.profile.achievements.add(id)) {
      this.steam.unlock(id);
      this.profile.save();
    }
  }

  public void afterPlay(TableState table, ScoreResult result) {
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
    }
    if (run.rules().size() >= RunState.RULE_SLOTS) {
      this.unlock("full_rules");
    }
  }

  public void runWon() {
    this.unlock("run_won");
  }
}
