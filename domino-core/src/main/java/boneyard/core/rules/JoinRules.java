package boneyard.core.rules;

import java.io.Serializable;

/**
 * Which joints are allowed this table. House rules and bosses change these.
 *
 * @param identical classic dominoes: the same number on both sides
 * @param seven Matador: both sides sum to 7
 */
public record JoinRules(boolean identical, boolean seven) implements Serializable {

  public static final JoinRules CLASSIC = new JoinRules(true, false);

  public JoinRules withSeven(boolean allowed) {
    return new JoinRules(this.identical, allowed);
  }

  public JoinRules withIdentical(boolean allowed) {
    return new JoinRules(allowed, this.seven);
  }
}
