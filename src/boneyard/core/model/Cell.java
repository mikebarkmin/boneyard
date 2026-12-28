package boneyard.core.model;

import java.util.List;

/** One square of the grid. */
public final class Cell {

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

  /** The cell in a save file: the occupant as the index of its stone in the grid's placed list. */
  public static final class Saved {
    public CellType type = CellType.NORMAL;
    public Restriction restriction = Restriction.NONE;
    public boolean fogged;
    /** The index of the occupant in the grid's placed stones, or -1. */
    public int occupant = -1;
  }

  /** @return this cell as save data; {@code placed} are the grid's placed stones, for the index */
  public Saved save(List<PlacedStone> placed) {
    Saved saved = new Saved();
    saved.type = this.type;
    saved.restriction = this.restriction;
    saved.fogged = this.fogged;
    saved.occupant = this.occupant == null ? -1 : placed.indexOf(this.occupant);
    return saved;
  }

  /** Rebuilds a cell from its save data. */
  public static Cell restore(Saved saved, List<PlacedStone> placed) {
    Cell cell = new Cell();
    cell.type = saved.type;
    cell.restriction = saved.restriction;
    cell.fogged = saved.fogged;
    cell.occupant = saved.occupant < 0 ? null : placed.get(saved.occupant);
    return cell;
  }
}
