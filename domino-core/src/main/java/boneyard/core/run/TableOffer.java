package boneyard.core.run;

import boneyard.core.content.Boss;
import boneyard.core.content.TableModifier;
import java.io.Serializable;

/**
 * A table the player can choose to play next.
 *
 * @param kind first, second or boss table of the hall
 * @param modifier the twist of a normal table (PLAIN for bosses)
 * @param boss the boss, or null
 * @param layout the grid template
 * @param target the score line
 * @param reward the amount for winning (plus 1 soul per unused play)
 */
public record TableOffer(TableKind kind, TableModifier modifier, Boss boss, String[] layout, long target,
    int reward) implements Serializable {}
