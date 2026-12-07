package boneyard.core.run;

import java.io.Serializable;

/**
 * What finishing a table gave.
 *
 * @param won whether the score line was reached
 * @param base the table's reward
 * @param unusedPlays 1 soul per play left
 * @param destroyedStones stones that left the bag (cracked cells, rotten stones that crumbled)
 */
public record TableReward(boolean won, int base, int unusedPlays, int destroyedStones) implements Serializable {

  public int total() {
    return this.won ? this.base + this.unusedPlays : 0;
  }
}
