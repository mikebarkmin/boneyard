package boneyard.core.scoring;

import java.io.Serializable;
import java.util.EnumMap;
import java.util.Map;

/** The level of every pattern for the current run. All start at level 1. */
public final class PatternLevels implements Serializable {

  private static final long serialVersionUID = 1L;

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
}
