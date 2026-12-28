package boneyard.core.run;

import boneyard.core.content.BagType;
import boneyard.core.content.Layouts;
import boneyard.core.content.TableModifier;

/**
 * The guided first plot: the plain bone bag, one stone (3|5) from an "earlier play" in the middle
 * of the board, and a hand chosen so the lessons work out: a Fives at once (the 5|2 on the 5 makes
 * the ends 3 + 2), then a Chain (3|1, 1|4, 4|0 one after the other on the 3). After this plot the
 * run goes on like any other.
 */
public final class Tutorial {

  /** A fixed seed, so the tutorial run is always the same. */
  public static final long SEED = 20261206L;
  public static final int[] START = {3, 5, 3, 3, 4, 3};
  public static final int[][] HAND = {{5, 2}, {3, 1}, {1, 4}, {4, 0}, {5, 5}, {2, 6}, {6, 6}};

  private Tutorial() {}

  public static RunState run() {
    return RunState.start(BagType.BONE, SEED);
  }

  /** The first plot of the tutorial run. */
  public static TableState table(RunState run) {
    TableState table = run.startTable(new TableOffer(TableKind.FIRST, TableModifier.PLAIN, null, Layouts.OPEN,
        Math.round(RunState.hallTarget(1)), 3));
    table.rig(START, HAND);
    return table;
  }
}
