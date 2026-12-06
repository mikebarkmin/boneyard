package boneyard.game.view;

import boneyard.core.model.Stone;
import boneyard.game.Assets;
import boneyard.game.Session;
import boneyard.game.Style;
import org.openpatch.scratch.Shader;
import org.openpatch.scratch.Sprite;

/**
 * A domino stone on screen, in the hand or on the grid: a 20 x 40 picture, always drawn at its
 * real size and turned only in quarter turns, so its pixels stay square. It glides to its target
 * position, and the stone shader gives it a sheen that follows the pointer and its inlay material.
 */
public class StoneSprite extends Sprite {

  private final Stone stone;
  private final String theme;
  private Shader shader;
  private boolean shaderOn;
  private String costume;
  private double targetX;
  private double targetY;
  private double glow;
  private boolean hovered;
  private boolean selected;
  private boolean marked;
  private Runnable onClick;

  public StoneSprite(Stone stone, String theme) {
    this.stone = stone;
    this.theme = theme;
    this.addShader();
    this.refreshCostume();
    if (Session.settings.quality == 0 && !stone.hasGhosts()) {
      // low quality: no shader, except on stones with ghost pips, which only the shader shows
      this.getShaders().reset();
      this.shaderOn = false;
    }
  }

  private void addShader() {
    this.shader = this.getShaders().add("stone", Assets.SHADER_STONE);
    this.shaderOn = true;
    this.shader.set("inlay", this.stone.inlay().ordinal());
    this.shader.set("hover", 0.0);
    this.shader.set("glow", 0.0);
    this.shader.set("marked", 0.0);
    this.shader.set("ghost", 0.0);
    this.shader.set("broken", 0.0);
    this.shader.set("light", 0.0, 0.0);
    this.shader.set("ghostA", 0);
    this.shader.set("ghostB", 0);
  }

  public Stone stone() {
    return this.stone;
  }

  /** Shows the stone as printed, with its ghost pips: in the hand, and after a tool changed it. */
  public void refreshCostume() {
    this.wear(Assets.stone(this.theme, this.stone));
    if (!this.shaderOn && this.stone.hasGhosts()) {
      this.addShader();
    }
    this.shader.set("inlay", this.stone.inlay().ordinal());
    boolean lowOnTop = this.lowOnTop();
    this.shader.set("ghostA", lowOnTop ? ghostMask(this.stone.top(), this.stone.ghostTop())
        : ghostMask(this.stone.bottom(), this.stone.ghostBottom()));
    this.shader.set("ghostB", lowOnTop ? ghostMask(this.stone.bottom(), this.stone.ghostBottom())
        : ghostMask(this.stone.top(), this.stone.ghostTop()));
  }

  /**
   * Shows the stone as the numbers it was placed as (on the board, and its preview there): a 3 with
   * a ghost pip placed as a 4 shows four pips.
   */
  public void showValues(int first, int second) {
    this.wear(Assets.stone(this.theme, Math.min(first, second), Math.max(first, second)));
    this.shader.set("ghostA", 0);
    this.shader.set("ghostB", 0);
  }

  private void wear(String path) {
    if (!path.equals(this.costume)) {
      this.costume = path;
      this.addCostume(path, path);
      this.switchCostume(path);
    }
  }

  /** The 3 x 3 pip spots each number uses (x, y), as in tools/build_assets.py PIP_LAYOUT. */
  private static final int[][][] LAYOUT = {
      {}, {{1, 1}}, {{0, 0}, {2, 2}}, {{0, 0}, {1, 1}, {2, 2}}, {{0, 0}, {2, 0}, {0, 2}, {2, 2}},
      {{0, 0}, {2, 0}, {1, 1}, {0, 2}, {2, 2}}, {{0, 0}, {0, 1}, {0, 2}, {2, 0}, {2, 1}, {2, 2}},
      {{0, 0}, {0, 1}, {0, 2}, {2, 0}, {2, 1}, {2, 2}, {1, 1}},
      {{0, 0}, {1, 0}, {2, 0}, {0, 1}, {2, 1}, {0, 2}, {1, 2}, {2, 2}},
      {{0, 0}, {1, 0}, {2, 0}, {0, 1}, {1, 1}, {2, 1}, {0, 2}, {1, 2}, {2, 2}}};
  /** Where ghost pips go, best first: the free spots of the half, the middle before the corners. */
  private static final int[][] GHOST_ORDER = {{1, 1}, {2, 0}, {0, 2}, {0, 0}, {2, 2}, {1, 0}, {1, 2}, {0, 1}, {2, 1}};

  /** @return the shader's bit mask (bit y*3+x) of the spots of {@code ghosts} ghost pips beside {@code pips} */
  static int ghostMask(int pips, int ghosts) {
    int used = 0;
    for (int[] spot : LAYOUT[Math.min(9, pips)]) {
      used |= 1 << (spot[1] * 3 + spot[0]);
    }
    int mask = 0;
    for (int[] spot : GHOST_ORDER) {
      int bit = 1 << (spot[1] * 3 + spot[0]);
      if (ghosts > 0 && (used & bit) == 0) {
        mask |= bit;
        ghosts--;
      }
    }
    return mask;
  }

  /** @return whether the stone's top half shows the smaller number (that is how pictures are drawn) */
  public boolean lowOnTop() {
    return this.stone.top() <= this.stone.bottom();
  }

  public void moveTo(double x, double y) {
    this.targetX = x;
    this.targetY = y;
  }

  public void jumpTo(double x, double y) {
    this.targetX = x;
    this.targetY = y;
    this.setPosition(x, y);
  }

  public void setGhost(boolean ghost) {
    this.shader.set("ghost", ghost ? 1.0 : 0.0);
  }

  /** A ghost that would break a joint turns red. */
  public void setBroken(boolean broken) {
    this.shader.set("broken", broken ? 1.0 : 0.0);
  }

  public void setSelected(boolean selected) {
    this.selected = selected;
  }

  public boolean isSelected() {
    return this.selected;
  }

  public void setMarked(boolean marked) {
    this.marked = marked;
  }

  public boolean isMarked() {
    return this.marked;
  }

  public boolean isHovered() {
    return this.hovered;
  }

  public void glow() {
    this.glow = 1;
  }

  public void onClick(Runnable action) {
    this.onClick = action;
  }

  @Override
  public void whenClicked() {
    if (this.onClick != null) {
      this.onClick.run();
    }
  }

  @Override
  public void run() {
    double k = Session.settings.reduceMotion ? 1 : 0.25;
    double x = this.getX() + (this.targetX - this.getX()) * k;
    double y = this.getY() + (this.targetY - this.getY()) * k;
    if (Math.abs(this.targetX - x) < 0.5 && Math.abs(this.targetY - y) < 0.5) {
      x = this.targetX;
      y = this.targetY;
    }
    this.setPosition(x, y);
    this.hovered = this.onClick != null && this.isTouchingMousePointer();
    this.glow *= 0.9;
    double mouseX = this.getStage() == null ? 0 : this.getStage().getMouseX() / (Style.WIDTH / 2.0);
    this.shader.set("light", mouseX, 0.0);
    this.shader.set("hover", this.hovered || this.selected ? 1.0 : 0.0);
    this.shader.set("glow", Session.settings.reduceFlashing ? this.glow * 0.4 : this.glow);
    this.shader.set("marked", this.marked ? 1.0 : 0.0);
  }
}
