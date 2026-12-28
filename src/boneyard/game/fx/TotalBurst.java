package boneyard.game.fx;

import boneyard.game.Session;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;

/**
 * The result of a play: a big number that slams onto the board (a few frames one font size too
 * large, then it lands), holds a moment, and flies into the score. Pixel text cannot be scaled
 * smoothly, so the slam steps between whole multiples of the font.
 */
public final class TotalBurst extends Sprite {

  private static final double SLAM = 0.07;
  private static final double FLY = 0.3;

  private final Label big;
  private final Label normal;
  private final double startX;
  private final double startY;
  private final double toX;
  private final double toY;
  private final double hold;
  private double age;

  /**
   * @param huge a play that beat the score line on its own: an even bigger slam, soul colours
   * @param hold seconds on the board before it flies to (toX, toY)
   */
  public TotalBurst(String text, boolean huge, double x, double y, double toX, double toY, double hold) {
    this.addCostume("w", boneyard.game.Assets.ui("white"));
    this.hide();
    this.disableHitbox();
    Color color = huge ? Style.SOULS : Style.BRASS_LIGHT;
    double size = huge ? Style.TEXT_HUGE : Style.TEXT_BIG;
    this.big = new Label(text, x, y, size + Style.TEXT, Style.BONE).withShadow().onLayer(Layer.FOREGROUND);
    this.normal = new Label(text, x, y, size, color).withShadow().onLayer(Layer.FOREGROUND);
    this.startX = x;
    this.startY = y;
    this.toX = toX;
    this.toY = toY;
    this.hold = hold;
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.big);
    this.getStage().add(this.normal);
    this.normal.hide();
  }

  @Override
  public void whenRemovedFromStage() {
    this.big.remove();
    this.normal.remove();
  }

  @Override
  public void run() {
    this.age += 1 / 60.0;
    if (this.age < SLAM) {
      return;
    }
    if (this.big.isVisible()) {
      this.big.hide();
      this.normal.show();
    }
    double t = (this.age - SLAM - this.hold) / FLY;
    if (t <= 0) {
      return;
    }
    if (t >= 1 || Session.settings.reduceMotion) {
      this.remove();
      return;
    }
    double e = t * t;   // speeds up into the score
    this.normal.setPosition(Math.round(this.startX + (this.toX - this.startX) * e),
        Math.round(this.startY + (this.toY - this.startY) * e));
  }
}
