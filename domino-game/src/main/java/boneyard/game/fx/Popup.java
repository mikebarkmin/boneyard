package boneyard.game.fx;

import boneyard.game.Assets;
import boneyard.game.Session;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;

/**
 * A floating "+30" or "x2 Mult" that pops up where something scored, rises and fades. The chip
 * behind the text says what kind of number it is: blue points, red Mult, gold souls.
 */
public class Popup extends Sprite {

  private static final double LIFE = 0.95;

  private final Label label;
  private final Label caption;
  private final double startY;
  private double age;

  /**
   * @param chip chip_points, chip_mult, chip_souls, chip_score, or null for text only
   * @param caption a small line above, e.g. the pattern name, or null
   */
  public Popup(String text, String chip, String caption, Color captionColor, double x, double y) {
    if (chip != null) {
      this.addCostume("chip", Assets.ui(chip));
      this.setNineSlice(4, 4, 4, 4);
      this.setWidth(Math.max(22, 10 + text.length() * 7));
      this.setHeight(16);
    }
    this.setPosition(x, y);
    this.startY = y;
    this.setLayer(Layer.FOREGROUND);
    this.disableHitbox();
    this.label = new Label(text, x, y, Style.TEXT, new Color(255, 255, 255));
    this.caption = caption == null ? null : new Label(caption, x, y + 16, Style.TEXT, captionColor);
    if (chip == null) {
      this.hide();
    }
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.label);
    if (this.caption != null) {
      this.getStage().add(this.caption);
    }
  }

  @Override
  public void whenRemovedFromStage() {
    this.label.remove();
    if (this.caption != null) {
      this.caption.remove();
    }
  }

  @Override
  public void run() {
    this.age += 1 / 60.0;
    double t = this.age / LIFE;
    double rise = Session.settings.reduceMotion ? 0 : 16 * (1 - Math.pow(1 - Math.min(1, t), 3));
    double y = Math.round(this.startY + rise);
    this.setY(y);
    this.label.setPosition(this.getX(), y);
    if (this.caption != null) {
      this.caption.setPosition(this.getX(), y + 16);
    }
    if (t > 0.7) {
      double fade = Math.max(0, 1 - (t - 0.7) / 0.3);
      this.setTransparency(100 * (1 - fade));
      this.label.setTextColor(new Color(255, 255, 255, 255 * fade));
      if (this.caption != null) {
        this.caption.hide();
      }
    }
    if (t >= 1) {
      this.remove();
    }
  }
}
