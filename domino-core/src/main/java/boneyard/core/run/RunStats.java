package boneyard.core.run;

import java.io.Serializable;

/** Numbers about a run, for the end screen and for achievements. */
public final class RunStats implements Serializable {

  private static final long serialVersionUID = 1L;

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
}
