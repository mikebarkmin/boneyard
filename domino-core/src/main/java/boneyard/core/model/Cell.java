package boneyard.core.model;

import java.io.Serializable;

/** One square of the grid. */
public final class Cell implements Serializable {

  private static final long serialVersionUID = 1L;

  private CellType type = CellType.NORMAL;
  private Restriction restriction = Restriction.NONE;
  private boolean fogged;
  private PlacedStone occupant;

  public CellType type() {
    return this.type;
  }

  public void setType(CellType type) {
    this.type = type;
  }

  public Restriction restriction() {
    return this.restriction;
  }

  public void setRestriction(Restriction restriction) {
    this.restriction = restriction;
  }

  /** A fogged cell hides its type until a stone is placed on it. */
  public boolean isFogged() {
    return this.fogged;
  }

  public void setFogged(boolean fogged) {
    this.fogged = fogged;
  }

  public PlacedStone occupant() {
    return this.occupant;
  }

  void setOccupant(PlacedStone occupant) {
    this.occupant = occupant;
  }

  public boolean isWall() {
    return this.type == CellType.WALL;
  }

  /** @return whether a stone half could go here (ignoring restrictions) */
  public boolean isFree() {
    return this.occupant == null && this.type != CellType.WALL;
  }
}
