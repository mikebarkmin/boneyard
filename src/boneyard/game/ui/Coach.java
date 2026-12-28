package boneyard.game.ui;

import boneyard.game.Assets;
import boneyard.game.Style;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.TextAlign;

/**
 * Ossa, speaking in a box over the top edge of the board: the tutorial's voice. It sits on the UI
 * layer, so it stays readable above the window that opens after a plot.
 */
public final class Coach {

  private final Panel panel;
  private final Sprite portrait;
  private final Label text;
  private final double top;
  private final double textWidth;

  public Coach(Stage stage, double cx, double top, double width) {
    this.top = top;
    this.textWidth = width - 68;
    this.panel = new Panel("panel", cx, top - 24, width, 48);
    this.panel.setLayer(Layer.UI);
    stage.add(this.panel);
    this.portrait = new Sprite();
    this.portrait.addCostume("ossa", Assets.portrait("bone_artist"));
    // half size: whole pixels, so the pixel art stays crisp
    this.portrait.setSize(50);
    this.portrait.setPosition(cx - width / 2 + 26, top - 24);
    this.portrait.disableHitbox();
    this.portrait.setLayer(Layer.UI);
    stage.add(this.portrait);
    this.text = new Label("", cx - width / 2 + 52, top - 22, Style.TEXT, Style.BONE, TextAlign.LEFT, this.textWidth);
    this.text.setLayer(Layer.UI);
    stage.add(this.text);
  }

  /** Shows a line of Ossa's (nothing happens if it is showing already). */
  public void say(String line) {
    if (!line.equals(this.text.getText())) {
      double textHeight = TextWrap.layout(line, Style.TEXT, this.textWidth).height();
      double height = Math.max(48, textHeight + 20);
      double center = this.top - height / 2;
      this.panel.setHeight(height);
      this.panel.setY(center);
      this.portrait.setY(center);
      this.text.setY(center + (textHeight - 20) / 2);
      this.text.showText(line);
    }
  }

  public void remove() {
    this.panel.remove();
    this.portrait.remove();
    this.text.remove();
  }
}
