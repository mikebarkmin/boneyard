package boneyard.core.content;

import boneyard.core.model.Stone;
import boneyard.core.rules.JoinRules;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/**
 * Something that changes the rules: a house rule, a boss or a table modifier. Every method has a
 * default that does nothing, so an effect only overrides the moments it cares about.
 *
 * <p>The table calls the effects in a fixed order: house rules from left to right, then the boss,
 * then the table modifier.
 */
public interface Effect {

  /** A table begins: the grid is built but empty, the hand is not drawn yet. */
  default void onTableStart(TableState table) {}

  /** Before the patterns are checked: switch patterns off or on, change cells. */
  default void beforeScoring(ScoreContext ctx) {}

  /** After patterns and stones: add points, Mult or souls. */
  default void onScore(ScoreContext ctx) {}

  /** After a play was scored and the hand refilled. */
  default void afterPlay(TableState table) {}

  /** A table is over, won or lost (only house rules hear this: they last the whole run). */
  default void onTableEnd(TableState table) {}

  /** After the player knocked (discarded) stones. */
  default void onKnock(TableState table, List<Stone> knocked) {}

  /** @return the joints allowed while this effect is active */
  default JoinRules joinRules(JoinRules rules) {
    return rules;
  }

  default int handSizeDelta() {
    return 0;
  }

  default int playsDelta() {
    return 0;
  }

  default int knocksDelta() {
    return 0;
  }

  default int stonesPerPlayDelta() {
    return 0;
  }
}
