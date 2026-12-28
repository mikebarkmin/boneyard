package boneyard.core.scoring;

import java.util.EnumMap;
import java.util.Map;

/** The level of every pattern for the current run. All start at level 1. */
public final class PatternLevels {

  private final Map<Pattern, Integer> levels = new EnumMap<>(Pattern.class);

  public PatternLevels() {
    for (Pattern p : Pattern.values()) {
      this.levels.put(p, 1);
    }
  }

  public int get(Pattern pattern) {
    return this.levels.get(pattern);
  }

  public void levelUp(Pattern pattern, int by) {
    this.levels.put(pattern, this.get(pattern) + by);
  }

  /** The levels in a save file. Public fields: the save format writes them as JSON. */
  public static final class Saved {
    public Map<Pattern, Integer> levels = new EnumMap<>(Pattern.class);
  }

  /** @return these levels as save data */
  public Saved save() {
    Saved saved = new Saved();
    saved.levels.putAll(this.levels);
    return saved;
  }

  /** Rebuilds the levels from their save data. */
  public static PatternLevels restore(Saved saved) {
    PatternLevels levels = new PatternLevels();
    levels.levels.putAll(saved.levels);
    return levels;
  }
}
