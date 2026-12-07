package boneyard.core.content;

import java.io.Serializable;

/**
 * The opponent of the third table of every hall. A boss does not play stones: it twists a rule
 * and/or reshapes the grid. Both are shown before the table starts, so a boss is a puzzle, not a
 * surprise. Each boss is one small class in {@code boneyard.core.content.bosses}.
 */
public abstract class Boss implements Effect, Serializable {

  private static final long serialVersionUID = 1L;

  private final String id;

  protected Boss(String id) {
    this.id = id;
  }

  public String id() {
    return this.id;
  }

  protected String source() {
    return "boss." + this.id;
  }

  /** @return the score line factor of this boss's table (bosses are harder than normal tables) */
  public double targetFactor() {
    return 2.0;
  }

  @Override
  public String toString() {
    return this.id;
  }
}
