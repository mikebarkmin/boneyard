package boneyard.game.view;

import boneyard.core.content.Boss;
import boneyard.core.model.Grid;
import boneyard.core.model.OpenEnd;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import boneyard.game.Assets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;

/**
 * Shows a {@link Grid}: a sprite per cell, a sprite per stone, rings on the open ends and a
 * ghost stone where the selected stone would go. It reads the model only in {@link #sync()}, so
 * the table decides when changes become visible (e.g. after a score animation).
 */
public final class GridView {

  private final Stage stage;
  private final TableState table;
  private final Grid grid;
  private final String theme;
  private final BoardStyle style;
  private final double cx;
  private final double cy;
  private final double cell;
  private final CellSprite[][] cells;
  private final Map<PlacedStone, StoneSprite> stones = new IdentityHashMap<>();
  private final List<Sprite> endMarkers = new ArrayList<>();
  /** A boss's seals and the cells its next move takes. */
  private final List<Sprite> bossMarks = new ArrayList<>();
  private StoneSprite ghost;
  /** The whole-number scale of the board's pictures. */
  private final int scale;

  /**
   * @param style the place: ground, walls and the fence around the board
   * @param cell the cell size in stage pixels: the cell pictures (20) times a whole number, so
   *     every art pixel stays a square block (40: everything on the board at double size)
   */
  public GridView(Stage stage, TableState table, String theme, BoardStyle style, double cx, double cy, double cell) {
    this.stage = stage;
    this.table = table;
    Grid grid = table.grid();
    this.grid = grid;
    this.theme = theme;
    this.style = style;
    this.cx = cx;
    this.cy = cy;
    this.cell = cell;
    this.cells = new CellSprite[grid.height()][grid.width()];
    this.scale = (int) Math.round(cell / 20);
    // the fence around the plot: a nine-slice whose open middle lets the ground show
    Sprite frame = new Sprite();
    frame.addCostume("frame", style.frame());
    frame.setNineSlice(4, 4, 4, 4);
    frame.setPosition(cx, cy);
    // sized in art pixels, then scaled like the cells: the fence's pixels match the board's
    frame.setWidth(grid.width() * 20 + 6);
    frame.setHeight(grid.height() * 20 + 6);
    frame.setSize(100 * this.scale);
    frame.disableHitbox();
    stage.add(frame);
    for (Pos p : grid.positions()) {
      CellSprite sprite = new CellSprite(p, this.cellX(p.x()), this.cellY(p.y()), style, this.scale);
      this.cells[p.y()][p.x()] = sprite;
      stage.add(sprite);
    }
    this.sync();
  }

  public double cellX(int x) {
    return this.cx + (x - (this.grid.width() - 1) / 2.0) * this.cell;
  }

  public double cellY(int y) {
    return this.cy - (y - (this.grid.height() - 1) / 2.0) * this.cell;
  }

  public double cellSize() {
    return this.cell;
  }

  public double centerX() {
    return this.cx;
  }

  public double centerY() {
    return this.cy;
  }

  /** @return the cell under a stage position, or null */
  public Pos posAt(double x, double y) {
    int gx = (int) Math.round((x - this.cx) / this.cell + (this.grid.width() - 1) / 2.0);
    int gy = (int) Math.round((this.cy - y) / this.cell + (this.grid.height() - 1) / 2.0);
    Pos p = new Pos(gx, gy);
    return this.grid.inBounds(p) ? p : null;
  }

  public CellSprite cellAt(Pos p) {
    return this.cells[p.y()][p.x()];
  }

  public StoneSprite spriteOf(PlacedStone stone) {
    return this.stones.get(stone);
  }

  /** Puts a stone sprite where a placement says: centred on its two cells, turned to fit. */
  public void place(StoneSprite sprite, Placement p) {
    double x = (this.cellX(p.first().x()) + this.cellX(p.second().x())) / 2;
    double y = (this.cellY(p.first().y()) + this.cellY(p.second().y())) / 2;
    sprite.moveTo(x, y);
    orient(sprite, p);
  }

  /** Turns the printed halves to their cells, preserving the stone's blinking ghost pips. */
  public static void orient(StoneSprite sprite, Placement p) {
    boolean firstIsPictureTop = p.firstIsTop() == sprite.lowOnTop();
    Pos from = firstIsPictureTop ? p.second() : p.first();
    Pos to = firstIsPictureTop ? p.first() : p.second();
    double compass = switch (from.dirTo(to)) {
      case UP -> 0;
      case RIGHT -> 90;
      case DOWN -> 180;
      case LEFT -> 270;
    };
    sprite.setDirection(90 + compass);
  }

  /** Takes over a sprite (e.g. from the hand) for a stone that is now on the grid. */
  public void adopt(PlacedStone stone, StoneSprite sprite) {
    sprite.onClick(null);
    sprite.setSelected(false);
    sprite.setMarked(false);
    sprite.setLayer(Layer.MAIN);
    sprite.setSize(100 * this.scale);
    this.stones.put(stone, sprite);
    this.place(sprite, stone.placement());
  }

  /** Gives up the sprite of a stone that left the grid (e.g. taken back into the hand). */
  public StoneSprite release(PlacedStone stone) {
    return this.stones.remove(stone);
  }

  /** Brings every sprite up to date with the model. */
  public void sync() {
    for (Pos p : this.grid.positions()) {
      this.cellAt(p).update(this.grid.cell(p));
    }
    List<PlacedStone> placed = this.grid.placed();
    this.stones.entrySet().removeIf(e -> {
      if (!placed.contains(e.getKey())) {
        e.getValue().remove();
        return true;
      }
      return false;
    });
    for (PlacedStone s : placed) {
      StoneSprite sprite = this.stones.get(s);
      if (sprite == null) {
        sprite = new StoneSprite(s.stone(), this.theme);
        this.stage.add(sprite);
        this.adopt(s, sprite);
        sprite.jumpTo((this.cellX(s.first().x()) + this.cellX(s.second().x())) / 2,
            (this.cellY(s.first().y()) + this.cellY(s.second().y())) / 2);
      }
      sprite.setSpent(s.play() < this.table.playNumber());
    }
    this.syncEnds();
  }

  /** Highlights the stones the staged play or hovered placement would wake. */
  public void showWakeTargets(Collection<Pos> staged, PlacedStone hovered) {
    this.stones.forEach((stone, sprite) -> sprite.setWakePreview(stone == hovered || staged.contains(stone.first())));
  }

  /** Rings mark the open ends; dead ends (no free cell next to them) are dimmed. */
  public void syncEnds() {
    for (Sprite s : this.endMarkers) {
      s.remove();
    }
    this.endMarkers.clear();
    for (OpenEnd end : this.grid.ends()) {
      Sprite ring = new Sprite();
      ring.addCostume("end", Assets.endMarker());
      ring.setSize(100 * this.scale);
      ring.setPosition(this.cellX(end.pos().x()), this.cellY(end.pos().y()));
      ring.setLayer(Layer.FOREGROUND);
      ring.disableHitbox();
      ring.setTransparency(this.grid.isDead(end) ? 75 : 10);
      this.endMarkers.add(ring);
      this.stage.add(ring);
    }
    this.syncBoss();
  }

  /**
   * A boss table: a wax seal on every unbroken seal, red brackets round the cells the boss's next
   * move takes. A staged stone hides what lies under it.
   */
  public void syncBoss() {
    for (Sprite s : this.bossMarks) {
      s.remove();
    }
    this.bossMarks.clear();
    Boss boss = this.table.boss();
    if (boss == null || boss.isBroken() || this.table.isOver()) {
      return;
    }
    for (Pos p : boss.seals()) {
      if (this.grid.cell(p).occupant() == null) {
        this.mark(p, "seal", false);
      }
    }
    if (!boss.isStunned()) {
      for (Pos p : boss.threat()) {
        if (this.grid.cell(p).isFree()) {
          this.mark(p, "threat", true);
        }
      }
    }
  }

  private void mark(Pos p, String picture, boolean pulsing) {
    Sprite mark = pulsing ? new Pulsing() : new Sprite();
    mark.addCostume(picture, Assets.ui(picture));
    mark.setSize(100 * this.scale);
    mark.setPosition(this.cellX(p.x()), this.cellY(p.y()));
    mark.setLayer(Layer.FOREGROUND);
    mark.disableHitbox();
    this.bossMarks.add(mark);
    this.stage.add(mark);
  }

  /** A threat mark breathes, so it reads as a warning and not as part of the ground. */
  private static final class Pulsing extends Sprite {
    private double t;

    @Override
    public void run() {
      this.t += 0.08;
      double reduce = boneyard.game.Session.settings.reduceFlashing ? 0.4 : 1;
      this.setTransparency(15 + 35 * reduce * (0.5 + 0.5 * Math.sin(this.t)));
    }
  }

  public void setHot(Collection<Pos> hot) {
    for (Pos p : this.grid.positions()) {
      this.cellAt(p).setHot(hot.contains(p));
    }
  }

  public void showGhost(Placement p) {
    if (this.ghost == null || this.ghost.stone() != p.stone()) {
      this.hideGhost();
      this.ghost = new StoneSprite(p.stone(), this.theme);
      this.ghost.setGhost(true);
      this.ghost.setSize(100 * this.scale);
      this.ghost.setLayer(Layer.FOREGROUND);
      this.ghost.disableHitbox();
      this.stage.add(this.ghost);
      this.place(this.ghost, p);
      this.ghost.jumpTo((this.cellX(p.first().x()) + this.cellX(p.second().x())) / 2,
          (this.cellY(p.first().y()) + this.cellY(p.second().y())) / 2);
    } else {
      this.place(this.ghost, p);
    }
    this.ghost.setBroken(p.join().isBroken());
  }

  public void hideGhost() {
    if (this.ghost != null) {
      this.ghost.remove();
      this.ghost = null;
    }
  }
}
