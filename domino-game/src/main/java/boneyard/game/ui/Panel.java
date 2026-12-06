package boneyard.game.ui;

import boneyard.game.Assets;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;

/** A brass-rimmed panel: a 16 x 16 nine-slice picture stretched to any size, keeping 4 px borders. */
public class Panel extends Sprite {

  public Panel(double x, double y, double width, double height) {
    this("panel", x, y, width, height);
  }

  /**
   * @param style the costume: panel, panel_dark, card, card_hover, slot ...
   */
  public Panel(String style, double x, double y, double width, double height) {
    this.addCostume(style, Assets.ui(style));
    this.setNineSlice(4, 4, 4, 4);
    this.setPosition(x, y);
    this.setWidth(width);
    this.setHeight(height);
    this.disableHitbox();
  }

  public Panel onLayer(Layer layer) {
    this.setLayer(layer);
    return this;
  }

  public Panel clickable() {
    this.enableHitbox();
    return this;
  }
}
