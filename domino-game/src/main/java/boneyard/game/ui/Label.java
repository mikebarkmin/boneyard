package boneyard.game.ui;

import boneyard.game.Style;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;

/**
 * A plain text, set up in one line. In pixel-art mode Scratch for Java uses its pixel font and
 * rounds every size to the font's pixel grid, so use {@link Style#TEXT}, {@link Style#TEXT_BIG}
 * or {@link Style#TEXT_HUGE}.
 *
 * <p>Texts that stand directly on a busy scene (not on a panel) get a drop shadow with
 * {@link #withShadow()}: a second, dark copy one pixel down and to the right, drawn first.
 */
public class Label extends Text {

  private static final Color SHADOW = new Color(20, 16, 30);

  private final double size;
  private final TextAlign align;
  private final double wrapWidth;
  private Label shadow;
  private double maxWidth;

  public Label(String text, double x, double y, double size, Color color) {
    this(text, x, y, size, color, TextAlign.CENTER, 0);
  }

  public Label(String text, double x, double y, double size, Color color, TextAlign align, double wrapWidth) {
    super(text, x, y, wrapWidth);
    this.size = size;
    this.align = align;
    this.wrapWidth = wrapWidth;
    this.setTextSize(size);
    this.setTextColor(color);
    this.setAlign(align);
  }

  public Label onLayer(Layer layer) {
    this.setLayer(layer);
    if (this.shadow != null) {
      this.shadow.setLayer(layer);
    }
    return this;
  }

  /** Fits a heading or number using the available whole-pixel font sizes. */
  public Label fitWidth(double width) {
    this.maxWidth = width;
    this.fit(this.getText());
    if (this.shadow != null) {
      this.shadow.fitWidth(width);
    }
    return this;
  }

  private void fit(String text) {
    if (this.maxWidth <= 0) {
      return;
    }
    double fitted = this.size;
    while (fitted > Style.TEXT && TextWrap.layout(text, fitted, 0).width() > this.maxWidth) {
      fitted = fitted > Style.TEXT_BIG ? Style.TEXT_BIG : Style.TEXT;
    }
    this.setTextSize(fitted);
  }

  /** Adds a drop shadow, one font pixel (more for bigger text) down and to the right. */
  public Label withShadow() {
    double d = Math.max(1, Math.round(this.size / Style.TEXT));
    this.shadow = new Label(this.getText(), this.getX() + d, this.getY() - d, this.size, SHADOW, this.align,
        this.wrapWidth).fitWidth(this.maxWidth);
    this.shadow.setLayer(this.getLayer());
    return this;
  }

  @Override
  public void showText(String text) {
    super.showText(text);
    this.fit(this.getText());
    if (this.shadow != null) {
      this.shadow.showText(text);
    }
  }

  @Override
  public void setPosition(double x, double y) {
    super.setPosition(x, y);
    if (this.shadow != null) {
      double d = Math.max(1, Math.round(this.size / Style.TEXT));
      this.shadow.setPosition(x + d, y - d);
    }
  }

  @Override
  public void show() {
    super.show();
    if (this.shadow != null) {
      this.shadow.show();
    }
  }

  @Override
  public void hide() {
    super.hide();
    if (this.shadow != null) {
      this.shadow.hide();
    }
  }

  @Override
  public void whenAddedToStage() {
    if (this.shadow != null) {
      this.getStage().add(this.shadow);
      this.goToFrontLayer();
    }
  }

  @Override
  public void whenRemovedFromStage() {
    if (this.shadow != null) {
      this.shadow.remove();
    }
  }
}
