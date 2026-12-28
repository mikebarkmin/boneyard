package boneyard.core.rules;

/**
 * Which joints are allowed this table. House rules and bosses change these.
 *
 * @param identical classic dominoes: the same number on both sides
 * @param seven Matador: both sides sum to 7
 */
public record JoinRules(boolean identical, boolean seven) {

  public static final JoinRules CLASSIC = new JoinRules(true, false);

  public JoinRules withSeven(boolean allowed) {
    return new JoinRules(this.identical, allowed);
  }

  public JoinRules withIdentical(boolean allowed) {
    return new JoinRules(allowed, this.seven);
  }

  /** The joints in a save file. Public fields: the save format writes them as JSON. */
  public static final class Saved {
    public boolean identical = true;
    public boolean seven;
  }

  /** @return these joints as save data */
  public Saved save() {
    Saved saved = new Saved();
    saved.identical = this.identical;
    saved.seven = this.seven;
    return saved;
  }

  /** Rebuilds the joints from their save data. */
  public static JoinRules restore(Saved saved) {
    return new JoinRules(saved.identical, saved.seven);
  }
}
