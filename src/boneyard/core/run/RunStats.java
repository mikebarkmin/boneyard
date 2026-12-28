package boneyard.core.run;

/** Numbers about a run, for the end screen and for achievements. */
public final class RunStats {

  private int tablesWon;
  private int bossesBeaten;
  private long bestPlay;
  private long totalScore;
  private int stonesPlaced;
  private int plays;

  void recordPlay(long score, int stones) {
    this.bestPlay = Math.max(this.bestPlay, score);
    this.totalScore += score;
    this.stonesPlaced += stones;
    this.plays++;
  }

  void recordWin(boolean boss) {
    this.tablesWon++;
    if (boss) {
      this.bossesBeaten++;
    }
  }

  public int tablesWon() {
    return this.tablesWon;
  }

  public int bossesBeaten() {
    return this.bossesBeaten;
  }

  public long bestPlay() {
    return this.bestPlay;
  }

  public long totalScore() {
    return this.totalScore;
  }

  public int stonesPlaced() {
    return this.stonesPlaced;
  }

  public int plays() {
    return this.plays;
  }

  /** The numbers in a save file. Public fields: the save format writes them as JSON. */
  public static final class Saved {
    public int tablesWon;
    public int bossesBeaten;
    public long bestPlay;
    public long totalScore;
    public int stonesPlaced;
    public int plays;
  }

  /** @return these numbers as save data */
  public Saved save() {
    Saved saved = new Saved();
    saved.tablesWon = this.tablesWon;
    saved.bossesBeaten = this.bossesBeaten;
    saved.bestPlay = this.bestPlay;
    saved.totalScore = this.totalScore;
    saved.stonesPlaced = this.stonesPlaced;
    saved.plays = this.plays;
    return saved;
  }

  /** Rebuilds the numbers from their save data. */
  public static RunStats restore(Saved saved) {
    RunStats stats = new RunStats();
    stats.tablesWon = saved.tablesWon;
    stats.bossesBeaten = saved.bossesBeaten;
    stats.bestPlay = saved.bestPlay;
    stats.totalScore = saved.totalScore;
    stats.stonesPlaced = saved.stonesPlaced;
    stats.plays = saved.plays;
    return stats;
  }
}
