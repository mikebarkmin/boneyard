package boneyard.game.ui;

import boneyard.game.Assets;
import boneyard.game.Style;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;

/**
 * A modal window in the UI layer: a dark veil over the whole stage that swallows clicks, a panel,
 * and whatever is added to it. {@link #close()} removes everything again.
 */
public class Overlay {

  private final Stage stage;
  private final double width;
  private final List<Sprite> sprites = new ArrayList<>();
  private final List<Text> texts = new ArrayList<>();
  private final List<Object[]> hints = new ArrayList<>();
  private boolean open = true;
  private Runnable onClose;

  public Overlay(Stage stage, double width, double height) {
    this.stage = stage;
    this.width = width;
    Sprite veil = new Sprite();
    veil.addCostume("veil", Assets.ui("white"));
    veil.setWidth(Style.WIDTH);
    veil.setHeight(Style.HEIGHT);
    veil.setTint(new Color(0, 0, 0));
    veil.setTransparency(28);
    veil.setLayer(Layer.UI);
    this.add(veil);
    if (width > 0) {
      this.add(new Panel("panel", 0, 0, width, height).onLayer(Layer.UI));
    }
  }

  public <T extends Sprite> T add(T sprite) {
    sprite.setLayer(Layer.UI);
    this.sprites.add(sprite);
    this.stage.add(sprite);
    return sprite;
  }

  public UiButton add(UiButton button) {
    button.onLayer(Layer.UI);
    this.sprites.add(button);
    this.stage.add(button);
    return button;
  }

  public <T extends Text> T add(T text) {
    text.setLayer(Layer.UI);
    this.texts.add(text);
    this.stage.add(text);
    return text;
  }

  public Label label(String text, double x, double y, double size, Color color) {
    return this.add(new Label(text, x, y, size, color));
  }

  /** Wrapped text, centred on x; its first line is at y and further lines hang below. */
  public Label paragraph(String text, double x, double y, double width) {
    return this.add(new Label(text, x, y, Style.TEXT, Style.BONE, TextAlign.CENTER, width));
  }

  /** A title in big letters. */
  public Label title(String text, double y, Color color) {
    return this.add(new Label(text, 0, y, Style.TEXT_BIG, color).fitWidth(this.width - 32));
  }

  public UiButton button(String text, double x, double y, double width, Runnable action) {
    return this.add(new UiButton(text, x, y, width, 22, action));
  }

  /** A rectangle (centre x, y; size w, h) that shows a tooltip under the pointer. */
  public void hint(double x, double y, double w, double h, String title, String body) {
    this.hints.add(new Object[] {x, y, w, h, title, body});
  }

  /** Called by the stage every tick while the overlay is open. */
  public void hover(Tooltip tooltip) {
    for (Object[] h : this.hints) {
      tooltip.requestIn((double) h[0], (double) h[1], (double) h[2], (double) h[3], (String) h[4], (String) h[5]);
    }
  }

  public void onClose(Runnable action) {
    this.onClose = action;
  }

  public boolean isOpen() {
    return this.open;
  }

  public void close() {
    if (!this.open) {
      return;
    }
    this.open = false;
    for (Sprite s : this.sprites) {
      s.remove();
    }
    for (Text t : this.texts) {
      t.remove();
    }
    if (this.onClose != null) {
      this.onClose.run();
    }
  }
}
