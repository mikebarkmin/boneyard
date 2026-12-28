package boneyard.core.run;

/**
 * What finishing a table gave.
 *
 * @param won whether the score line was reached
 * @param base the table's reward
 * @param unusedPlays 1 soul per play left
 * @param destroyedStones stones that left the bag (cracked cells, rotten stones that crumbled)
 */
public record TableReward(boolean won, int base, int unusedPlays, int destroyedStones) {

  public int total() {
    return this.won ? this.base + this.unusedPlays : 0;
  }

  /** The reward in a save file. Public fields: the save format writes them as JSON. */
  public static final class Saved {
    public boolean won;
    public int base;
    public int unusedPlays;
    public int destroyedStones;
  }

  /** @return this reward as save data */
  public Saved save() {
    Saved saved = new Saved();
    saved.won = this.won;
    saved.base = this.base;
    saved.unusedPlays = this.unusedPlays;
    saved.destroyedStones = this.destroyedStones;
    return saved;
  }

  /** Rebuilds a reward from its save data. */
  public static TableReward restore(Saved saved) {
    return new TableReward(saved.won, saved.base, saved.unusedPlays, saved.destroyedStones);
  }
}
