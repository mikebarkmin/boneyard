package boneyard.game.view;

import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Pos;
import boneyard.core.model.Restriction;
import boneyard.game.Assets;
import boneyard.game.Session;
import org.openpatch.scratch.Shader;
import org.openpatch.scratch.Sprite;

/**
 * One 20 x 20 grid cell, in three layers: the ground of the board style (one of four variants,
 * fixed per position so the board does not look tiled), an object lying on it (a candle, coins,
 * a tombstone on a wall, fog …) and a restriction badge. The cell shader lights the ground when
 * the selected stone can go here and makes the object breathe.
 */
public class CellSprite extends Sprite {

  private final Pos pos;
  private final Shader shader;
  private final Sprite object = new Sprite();
  private final Shader objectShader;
  private final Sprite restriction = new Sprite();
  private Restriction shownRestriction = Restriction.NONE;
  private double pulse;
  private boolean hot;

  /** @param scale whole-number scale of the 20 x 20 pictures (2: a 40 x 40 cell) */
  public CellSprite(Pos pos, double x, double y, BoardStyle style, int scale) {
    this.pos = pos;
    // a fixed scatter of the four ground pictures
    int variant = Math.floorMod(pos.x() * 7 + pos.y() * 13 + pos.x() * pos.y(), 11) % 4;
    this.addCostume("ground", style.ground(variant));
    this.setPosition(x, y);
    this.setSize(100 * scale);
    this.object.setSize(100 * scale);
    this.restriction.setSize(100 * scale);
    this.disableHitbox();
    this.shader = this.getShaders().add("cell", Assets.SHADER_CELL);
    this.shader.set("kind", 0);
    this.shader.set("seed", (pos.x() * 7 + pos.y() * 13) % 17 / 17.0);

    for (CellType type : CellType.values()) {
      if (type == CellType.WALL) {
        this.object.addCostume(type.name(), style.wall());
      } else if (type != CellType.NORMAL) {
        this.object.addCostume(type.name(), Assets.cell(type));
      }
    }
    this.object.addCostume("FOG", Assets.fog());
    this.object.setPosition(x, y);
    this.object.disableHitbox();
    this.object.hide();
    this.objectShader = this.object.getShaders().add("cell", Assets.SHADER_CELL);
    this.objectShader.set("seed", (pos.x() * 5 + pos.y() * 11) % 17 / 17.0);
    this.objectShader.set("hot", 0.0);
    if (Session.settings.quality == 0) {
      this.getShaders().reset();
      this.object.getShaders().reset();
    }

    for (Restriction r : Restriction.values()) {
      if (r != Restriction.NONE) {
        this.restriction.addCostume(r.name(), Assets.restriction(r));
      }
    }
    this.restriction.setPosition(x, y);
    this.restriction.disableHitbox();
    this.restriction.hide();
  }

  public Pos pos() {
    return this.pos;
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.object);
    this.getStage().add(this.restriction);
  }

  @Override
  public void whenRemovedFromStage() {
    this.object.remove();
    this.restriction.remove();
  }

  /** Shows what the cell is now. */
  public void update(Cell cell) {
    if (cell.isFogged()) {
      this.object.switchCostume("FOG");
      this.objectShader.set("kind", 10);
      this.object.show();
    } else if (cell.type() == CellType.NORMAL) {
      this.object.hide();
    } else {
      this.object.switchCostume(cell.type().name());
      this.objectShader.set("kind", cell.type().ordinal());
      this.object.show();
    }
    if (cell.restriction() != this.shownRestriction) {
      this.shownRestriction = cell.restriction();
      if (cell.restriction() == Restriction.NONE) {
        this.restriction.hide();
      } else {
        this.restriction.switchCostume(cell.restriction().name());
        this.restriction.show();
      }
    }
  }

  public void setHot(boolean hot) {
    this.hot = hot;
  }

  public void pulse() {
    this.pulse = 1;
  }

  @Override
  public void run() {
    this.pulse *= 0.9;
    double shown = Session.settings.reduceFlashing ? this.pulse * 0.4 : this.pulse;
    this.shader.set("pulse", shown);
    this.objectShader.set("pulse", shown);
    this.shader.set("hot", this.hot ? 1.0 : 0.0);
  }
}
