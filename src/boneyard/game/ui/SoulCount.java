package boneyard.game.ui;

import boneyard.game.Assets;
import boneyard.game.Style;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;

/**
 * An amount of souls, the game's currency: the soul icon and a number, centred together on a
 * point. The pixel font has no soul sign, so the icon is a small sprite placed right before the
 * number; {@link TextWrap} measures the number to centre both.
 */
public class SoulCount extends Sprite {

  private static final double ICON_W = 10;
  private static final double GAP = 3;

  private final Label label;
  private final double cx;
  private final double scale;
  private String prefix = "";

  /** @param size Style.TEXT or Style.TEXT_BIG; the icon grows with the text */
  public SoulCount(double x, double y, double size) {
    this.cx = x;
    this.scale = Math.round(size / Style.TEXT);
    this.addCostume("soul", Assets.ui("soul"));
    this.setSize(this.scale * 100);
    this.disableHitbox();
    this.label = new Label("", x, y, size, Style.SOULS, TextAlign.LEFT, 0).withShadow();
    this.setPosition(x, y);
  }

  /** Text before the icon, e.g. "+". */
  public SoulCount withPrefix(String prefix) {
    this.prefix = prefix;
    return this;
  }

  /** Sets the space available for the amount and its icon. */
  public SoulCount fitWidth(double width) {
    this.label.fitWidth(width - (ICON_W + GAP) * this.scale);
    return this;
  }

  public SoulCount onLayer(Layer layer) {
    this.setLayer(layer);
    this.label.onLayer(layer);
    return this;
  }

  public void setValue(long souls) {
    String text = this.prefix + souls;
    this.label.showText(text);
    double scale = Math.round(this.label.getTextSize() / Style.TEXT);
    this.setSize(scale * 100);
    double textW = TextWrap.width(text) * scale;
    double total = (ICON_W + GAP) * scale + textW;
    double left = Math.round(this.cx - total / 2);
    double y = this.label.getY();
    this.label.setPosition(left, y);
    // the icon after the number, its centre on whole pixels (it is 10 x 12, even)
    this.setPosition(left + textW + (GAP + ICON_W / 2) * scale, Math.round(y - scale));
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.label);
  }

  @Override
  public void whenRemovedFromStage() {
    this.label.remove();
  }

  @Override
  public void show() {
    super.show();
    this.label.show();
  }

  @Override
  public void hide() {
    super.hide();
    this.label.hide();
  }
}
