package boneyard.game.ui;

import boneyard.game.Assets;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;

/**
 * A panel: a nine-slice picture stretched to any size. The big brass-rimmed {@code panel} is 20 x 20
 * and keeps 6 px borders; the others (cards, slots, chips, shade) are smaller and keep 4 px.
 */
public class Panel extends Sprite {

  public Panel(double x, double y, double width, double height) {
    this("panel", x, y, width, height);
  }

  /**
   * @param style the costume: panel, panel_dark, card, card_hover, slot ...
   */
  public Panel(String style, double x, double y, double width, double height) {
    this.addCostume(style, Assets.ui(style));
    int border = style.equals("panel") ? 6 : 4;
    this.setNineSlice(border, border, border, border);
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
