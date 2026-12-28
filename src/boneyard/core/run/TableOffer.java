package boneyard.core.run;

import boneyard.core.content.Boss;
import boneyard.core.content.TableModifier;
import java.util.List;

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
    int reward) {

  /** The offer in a save file: the boss as the index into the run's bosses, -1 for none. */
  public static final class Saved {
    public TableKind kind;
    public TableModifier modifier;
    public int boss = -1;
    public String[] layout;
    public long target;
    public int reward;
  }

  /** @return this offer as save data; {@code bosses} are the run's bosses, for the boss index */
  public Saved save(List<Boss> bosses) {
    Saved saved = new Saved();
    saved.kind = this.kind;
    saved.modifier = this.modifier;
    saved.boss = this.boss == null ? -1 : bosses.indexOf(this.boss);
    saved.layout = this.layout.clone();
    saved.target = this.target;
    saved.reward = this.reward;
    return saved;
  }

  /** Rebuilds an offer from its save data; the boss is the run's own instance. */
  public static TableOffer restore(Saved saved, List<Boss> bosses) {
    return new TableOffer(saved.kind, saved.modifier, saved.boss < 0 ? null : bosses.get(saved.boss),
        saved.layout, saved.target, saved.reward);
  }
}
