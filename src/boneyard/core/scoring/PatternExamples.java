package boneyard.core.scoring;

import boneyard.core.model.Grid;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.core.rules.JoinRules;
import boneyard.core.rules.LegalMoves;
import java.util.ArrayList;
import java.util.List;

/**
 * A small board for every pattern, laid out stone by stone with the real rules, so the patterns
 * window can show what a pattern looks like instead of only saying it. A test checks that every
 * example really scores its pattern.
 */
public final class PatternExamples {

  /** The examples are laid out on a board of this size. */
  public static final String[] LAYOUT = {"......", "......", "......"};

  /**
   * @param grid the board after the play
   * @param play the stones of the play (the last ones laid)
   * @param handEmpty whether hand and boneyard are empty (for Domino!)
   */
  public record Example(Grid grid, List<PlacedStone> play, boolean handEmpty) {}

  private PatternExamples() {}

  public static Example of(Pattern pattern) {
    Builder b = new Builder(pattern == Pattern.MATADOR ? new JoinRules(true, true) : JoinRules.CLASSIC);
    switch (pattern) {
      case FIVES -> b.lay(4, 1, 1, 1, 2, 1).play().lay(1, 6, 3, 1, 4, 1);
      case BERGEN -> b.lay(3, 5, 1, 1, 2, 1).play().lay(5, 3, 3, 1, 4, 1);
      case DOUBLE_BERGEN -> b.lay(4, 4, 1, 1, 2, 1).lay(4, 2, 3, 1, 4, 1).play().lay(2, 4, 4, 2, 5, 2);
      case LOCK -> b.lay(3, 1, 1, 1, 2, 1).lay(1, 3, 3, 1, 4, 1).play().lay(3, 3, 4, 2, 5, 2);
      case CHAIN -> b.play().lay(1, 2, 0, 1, 1, 1).lay(2, 3, 2, 1, 3, 1).lay(3, 6, 4, 1, 5, 1);
      case SPINNER -> b.lay(1, 3, 1, 1, 2, 1).lay(3, 3, 3, 1, 4, 1).play().lay(1, 1, 0, 1, 0, 0);
      case BLANK_WALL -> b.lay(0, 3, 1, 1, 2, 1).play().lay(3, 0, 3, 1, 4, 1);
      case DOMINO -> b.lay(2, 5, 1, 1, 2, 1).play().lay(5, 1, 3, 1, 4, 1);
      case MATADOR -> b.lay(2, 5, 1, 1, 2, 1).play().lay(2, 4, 3, 1, 4, 1);
    }
    return new Example(b.grid, b.play, pattern == Pattern.DOMINO);
  }

  /** Lays stones by the numbers and cells they should take, as a player would. */
  private static final class Builder {
    private final Grid grid = Grid.fromTemplate(LAYOUT);
    private final JoinRules rules;
    private final List<PlacedStone> play = new ArrayList<>();
    private boolean inPlay;
    private int id;

    Builder(JoinRules rules) {
      this.rules = rules;
    }

    /** The stones from here on are this play's. */
    Builder play() {
      this.inPlay = true;
      return this;
    }

    /** Lays a stone showing {@code a} on (x1, y1) and {@code b} on (x2, y2), joined to whatever is there. */
    Builder lay(int a, int b, int x1, int y1, int x2, int y2) {
      Stone stone = new Stone(this.id++, a, b);
      Pos first = new Pos(x1, y1);
      Pos second = new Pos(x2, y2);
      Placement placement = LegalMoves.forStone(this.grid, stone, this.rules).stream()
          .filter(p -> p.first().equals(first) && p.second().equals(second) && p.firstValue() == a
              && !p.join().isBroken())
          .findFirst().orElseThrow(() -> new IllegalStateException("cannot lay " + stone + " at " + first));
      PlacedStone placed = this.grid.place(placement, this.inPlay ? 2 : 1);
      if (this.inPlay) {
        this.play.add(placed);
      }
      return this;
    }
  }
}
