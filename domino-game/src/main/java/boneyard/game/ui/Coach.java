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
  private String shown = "";

  public Coach(Stage stage, double cx, double cy, double width) {
    this.panel = new Panel("panel", cx, cy, width, 58);
    this.panel.disableHitbox();
    this.panel.setLayer(Layer.UI);
    stage.add(this.panel);
    this.portrait = new Sprite();
    this.portrait.addCostume("ossa", Assets.portrait("bone_artist"));
    // half size: whole pixels, so the pixel art stays crisp
    this.portrait.setSize(50);
    this.portrait.setPosition(cx - width / 2 + 22, cy);
    this.portrait.disableHitbox();
    this.portrait.setLayer(Layer.UI);
    stage.add(this.portrait);
    this.text = new Label("", cx - width / 2 + 44, cy + 19, Style.TEXT, Style.BONE, TextAlign.LEFT, width - 54);
    this.text.setLayer(Layer.UI);
    stage.add(this.text);
  }

  /** Shows a line of Ossa's (nothing happens if it is showing already). */
  public void say(String line) {
    if (!line.equals(this.shown)) {
      this.shown = line;
      this.text.showText(line);
    }
  }

  public void remove() {
    this.panel.remove();
    this.portrait.remove();
    this.text.remove();
  }
}
