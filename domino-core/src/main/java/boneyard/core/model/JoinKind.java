package boneyard.core.model;

/** How a stone was attached to an open end. */
public enum JoinKind {
  /** The first stone of a table: it attaches to nothing. */
  SET,
  /** Same number on both sides of the joint: classic dominoes. */
  MATCH,
  /** Both sides of the joint sum to 7: the Matador rule. */
  SEVEN,
  /** A wild stone joined something it did not match. */
  WILD,
  /**
   * The numbers do not match. Allowed, but it is a mistake (or a sacrifice): the play's final Mult
   * is halved for every broken joint.
   */
  BROKEN;

  /** @return whether this joint costs the play (see {@link #BROKEN}) */
  public boolean isBroken() {
    return this == BROKEN;
  }
}
