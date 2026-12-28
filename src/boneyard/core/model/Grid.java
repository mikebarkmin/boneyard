package boneyard.core.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * The board of one table: a grid of cells, the stones on it and their open ends.
 *
 * <p>The grid knows nothing about scoring. It only answers "where can stones go" and keeps track
 * of the open ends. {@link #undo()} takes back the last placement, which the table uses while the
 * player is still arranging the stones of a play.
 */
public final class Grid {

  private final int width;
  private final int height;
  private final Cell[][] cells;
  private final List<PlacedStone> placed = new ArrayList<>();
  private List<OpenEnd> ends = new ArrayList<>();
  /** The open ends before each placement, for undo. */
  private final Deque<List<OpenEnd>> history = new ArrayDeque<>();

  public Grid(int width, int height) {
    this.width = width;
    this.height = height;
    this.cells = new Cell[height][width];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        this.cells[y][x] = new Cell();
      }
    }
  }

  /**
   * Builds a grid from a text template, one string per row:
   * {@code .} normal, {@code #} wall, {@code +} bonus, {@code x} curse, {@code -} minus,
   * {@code d} doubles only, {@code ?} dice, {@code $} gold, {@code 2} double pip, {@code c} cracked.
   */
  public static Grid fromTemplate(String... rows) {
    Grid grid = new Grid(rows[0].length(), rows.length);
    for (int y = 0; y < rows.length; y++) {
      for (int x = 0; x < rows[y].length(); x++) {
        Cell cell = grid.cells[y][x];
        switch (rows[y].charAt(x)) {
          case '#' -> cell.setType(CellType.WALL);
          case '+' -> cell.setType(CellType.BONUS);
          case 'x' -> cell.setType(CellType.CURSE);
          case '-' -> cell.setType(CellType.MINUS);
          case '?' -> cell.setType(CellType.DICE);
          case '$' -> cell.setType(CellType.GOLD);
          case '2' -> cell.setType(CellType.DOUBLE_PIP);
          case 'c' -> cell.setType(CellType.CRACKED);
          case 'd' -> cell.setRestriction(Restriction.DOUBLES);
          default -> { }
        }
      }
    }
    return grid;
  }

  public int width() {
    return this.width;
  }

  public int height() {
    return this.height;
  }

  public boolean inBounds(Pos pos) {
    return pos.x() >= 0 && pos.y() >= 0 && pos.x() < this.width && pos.y() < this.height;
  }

  public Cell cell(Pos pos) {
    return this.cells[pos.y()][pos.x()];
  }

  public Cell cell(int x, int y) {
    return this.cells[y][x];
  }

  /** @return whether a stone half could be put on this cell */
  public boolean isFree(Pos pos) {
    return this.inBounds(pos) && this.cell(pos).isFree();
  }

  public boolean isEmpty() {
    return this.placed.isEmpty();
  }

  public List<PlacedStone> placed() {
    return Collections.unmodifiableList(this.placed);
  }

  public List<OpenEnd> ends() {
    return Collections.unmodifiableList(this.ends);
  }

  /** @return the values of all open ends, live and dead */
  public List<Integer> endValues() {
    List<Integer> values = new ArrayList<>();
    for (OpenEnd end : this.ends) {
      values.add(end.value());
    }
    return values;
  }

  public int endSum() {
    int sum = 0;
    for (OpenEnd end : this.ends) {
      sum += end.value();
    }
    return sum;
  }

  /** An end is dead when no free cell is next to it: nothing can attach there any more. */
  public boolean isDead(OpenEnd end) {
    for (Pos n : end.pos().neighbours()) {
      if (this.isFree(n)) {
        return false;
      }
    }
    return true;
  }

  /** @return all cells, row by row */
  public List<Pos> positions() {
    List<Pos> result = new ArrayList<>(this.width * this.height);
    for (int y = 0; y < this.height; y++) {
      for (int x = 0; x < this.width; x++) {
        result.add(new Pos(x, y));
      }
    }
    return result;
  }

  /** @return how many cells next to this one hold a stone of another placement */
  public int occupiedNeighbours(PlacedStone stone) {
    int count = 0;
    for (Pos cellPos : List.of(stone.first(), stone.second())) {
      for (Pos n : cellPos.neighbours()) {
        if (this.inBounds(n) && this.cell(n).occupant() != null && this.cell(n).occupant() != stone) {
          count++;
        }
      }
    }
    return count;
  }

  /**
   * Puts a stone on the grid. The placement must be legal (see {@code LegalMoves}).
   *
   * @param placement the move
   * @param play the number of the current play
   * @return the stone as it lies on the grid
   */
  public PlacedStone place(Placement placement, int play) {
    this.history.push(new ArrayList<>(this.ends));
    PlacedStone stone = new PlacedStone(placement, placement.end() == null ? null : placement.end().owner(), play);
    this.cell(placement.first()).setOccupant(stone);
    this.cell(placement.second()).setOccupant(stone);
    this.cell(placement.first()).setFogged(false);
    this.cell(placement.second()).setFogged(false);
    this.placed.add(stone);
    OpenEnd end = placement.end();
    if (end == null) {
      this.ends.add(new OpenEnd(placement.first(), placement.firstValue(), stone));
    } else {
      this.ends.remove(end);
      end.owner().setValueAt(end.pos(), placement.endValue());
    }
    this.ends.add(new OpenEnd(placement.second(), placement.secondValue(), stone));
    if (end != null && stone.isDouble()) {
      // A double branches when it is laid, keeping the already matched half open.
      this.ends.add(new OpenEnd(placement.first(), placement.firstValue(), stone));
    }
    return stone;
  }

  /** Takes back the last placement. Fog that was lifted stays lifted. */
  public PlacedStone undo() {
    if (this.placed.isEmpty()) {
      return null;
    }
    PlacedStone last = this.placed.remove(this.placed.size() - 1);
    this.cell(last.first()).setOccupant(null);
    this.cell(last.second()).setOccupant(null);
    OpenEnd end = last.placement().end();
    if (end != null) {
      end.owner().setValueAt(end.pos(), end.value());
    }
    this.ends = this.history.pop();
    return last;
  }

  /** Forgets the undo history: the stones placed so far are final. */
  public void commit() {
    this.history.clear();
  }

  /** The grid in a save file. Public fields: the save format writes them as JSON. */
  public static final class Saved {
    public int width;
    public int height;
    /** All cells, row by row. */
    public List<Cell.Saved> cells = new ArrayList<>();
    public List<PlacedStone.Saved> placed = new ArrayList<>();
    public List<OpenEnd.Saved> ends = new ArrayList<>();
    /** The open ends before each placement, newest first, for undo. */
    public List<List<OpenEnd.Saved>> history = new ArrayList<>();
  }

  /** @return this grid as save data */
  public Saved save() {
    Saved saved = new Saved();
    saved.width = this.width;
    saved.height = this.height;
    for (int y = 0; y < this.height; y++) {
      for (int x = 0; x < this.width; x++) {
        saved.cells.add(this.cells[y][x].save(this.placed));
      }
    }
    for (PlacedStone stone : this.placed) {
      saved.placed.add(stone.save(this.placed));
    }
    for (OpenEnd end : this.ends) {
      saved.ends.add(end.save(this.placed));
    }
    for (List<OpenEnd> before : this.history) {
      List<OpenEnd.Saved> row = new ArrayList<>();
      for (OpenEnd end : before) {
        row.add(end.save(this.placed));
      }
      saved.history.add(row);
    }
    return saved;
  }

  /** Rebuilds a grid from its save data; the stones come from the cache, so they stay shared. */
  public static Grid restore(Saved saved, StoneCache stones) {
    Grid grid = new Grid(saved.width, saved.height);
    List<PlacedStone> placed = grid.placed;
    for (PlacedStone.Saved stone : saved.placed) {
      placed.add(PlacedStone.restore(stone, stones, placed));
    }
    for (OpenEnd.Saved end : saved.ends) {
      grid.ends.add(OpenEnd.restore(end, placed));
    }
    // the history is saved newest first, as the deque iterates; pushing reverses it back
    for (int i = saved.history.size() - 1; i >= 0; i--) {
      List<OpenEnd> before = new ArrayList<>();
      for (OpenEnd.Saved end : saved.history.get(i)) {
        before.add(OpenEnd.restore(end, placed));
      }
      grid.history.push(before);
    }
    int at = 0;
    for (int y = 0; y < saved.height; y++) {
      for (int x = 0; x < saved.width; x++) {
        grid.cells[y][x] = Cell.restore(saved.cells.get(at++), placed);
      }
    }
    return grid;
  }
}
