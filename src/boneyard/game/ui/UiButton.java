package boneyard.game.ui;

import boneyard.game.Assets;
import boneyard.game.Sfx;
import boneyard.game.Style;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Stage;

/**
 * A button: a nine-slice sprite with a label. It lights up under the pointer, plays a click and
 * runs its action on a left click.
 */
public class UiButton extends Sprite {

  private final Label label;
  private final String variant;
  private Runnable action;
  private boolean enabled = true;
  private boolean hovered;
  private Tooltip tooltip;
  private String tipTitle;
  private String tipBody;
  /** The soul icon after a price, or null for a button without one. */
  private Sprite soul;
  /** The width asked for; the button grows past it when its label needs the room. */
  private final double minWidth;
  /** Room between the label and the button's edges, left and right together. */
  private static final double PADDING = 16;

  /**
   * @param variant "button" (crimson), "button_green" or "button_blue"; each has a hover and a
   *     pressed costume
   */
  public UiButton(String text, double x, double y, double width, double height, String variant, Runnable action) {
    this.variant = variant;
    this.action = action;
    this.addCostume("normal", Assets.ui(variant));
    this.addCostume("hover", Assets.ui(variant + "_hover"));
    this.addCostume("pressed", Assets.ui(variant + "_pressed"));
    this.addCostume("disabled", Assets.ui("button_disabled"));
    this.setNineSlice(4, 4, 5, 4);
    this.minWidth = width;
    this.fit(text);
    this.setHeight(height);
    this.label = new Label(text, x, y + 1, Style.TEXT, Style.BONE);
    this.setPosition(x, y);
  }

  public UiButton(String text, double x, double y, double width, double height, Runnable action) {
    this(text, x, y, width, height, "button", action);
  }

  public UiButton withTooltip(Tooltip tooltip, String title, String body) {
    this.tooltip = tooltip;
    this.tipTitle = title;
    this.tipBody = body;
    return this;
  }

  /** Never narrower than the label: a long translation widens the button instead of overflowing. */
  private void fit(String text) {
    this.setWidth(Math.max(this.minWidth, Math.ceil(TextWrap.width(text) + PADDING)));
  }

  public void setText(String text) {
    this.fit(text);
    this.label.showText(text);
    if (this.soul != null) {
      this.soul.hide();
      this.label.setPosition(this.getX(), this.getY() + 1);
    }
  }

  /** Shows a price: the text, the number of souls and the soul icon, centred together. */
  public UiButton setPrice(String text, int souls) {
    String shown = text + "  " + souls;
    this.setWidth(Math.max(this.minWidth, Math.ceil(TextWrap.width(shown) + 13 + PADDING)));
    this.label.showText(shown);
    if (this.soul == null) {
      this.soul = new Sprite();
      this.soul.addCostume("soul", Assets.ui("soul"));
      this.soul.disableHitbox();
      this.soul.setLayer(this.getLayer());
      if (this.getStage() != null) {
        this.getStage().add(this.soul);
      }
    }
    this.placePrice();
    if (this.isVisible()) {
      this.soul.show();
    }
    return this;
  }

  private void placePrice() {
    double textW = TextWrap.width(this.label.getText());
    double left = Math.round(this.getX() - (textW + 13) / 2);
    this.label.setPosition(left + textW / 2, this.getY() + 1);
    this.soul.setPosition(left + textW + 8, this.getY());
  }

  public void setAction(Runnable action) {
    this.action = action;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public boolean isEnabled() {
    return this.enabled;
  }

  public UiButton onLayer(Layer layer) {
    this.setLayer(layer);
    this.label.setLayer(layer);
    if (this.soul != null) {
      this.soul.setLayer(layer);
    }
    return this;
  }

  @Override
  public void setPosition(double x, double y) {
    super.setPosition(x, y);
    if (this.label != null) {
      this.label.setPosition(x, y + 1);
    }
    if (this.soul != null && this.soul.isVisible()) {
      this.placePrice();
    }
  }

  @Override
  public void show() {
    super.show();
    this.label.show();
    if (this.soul != null) {
      this.soul.show();
    }
  }

  @Override
  public void hide() {
    super.hide();
    this.label.hide();
    if (this.soul != null) {
      this.soul.hide();
    }
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.label);
    if (this.soul != null) {
      this.getStage().add(this.soul);
    }
  }

  @Override
  public void whenRemovedFromStage() {
    this.label.remove();
    if (this.soul != null) {
      this.soul.remove();
    }
  }

  @Override
  public void run() {
    boolean over = this.isVisible() && this.isTouchingMousePointer();
    if (over && !this.hovered && this.enabled) {
      Sfx.play(this.getStage(), Sfx.HOVER, 14);
    }
    this.hovered = over;
    // held down, the tablet sinks onto its lip and its label goes down with it
    boolean pressed = over && this.enabled && this.isMouseDown();
    this.switchCostume(!this.enabled ? "disabled" : pressed ? "pressed" : over ? "hover" : "normal");
    if (this.soul == null || !this.soul.isVisible()) {
      this.label.setPosition(this.getX(), this.getY() + (pressed ? -1 : 1));
    }
    this.label.setTextColor(this.enabled ? Style.BONE : Style.MUTED);
    if (over && this.tooltip != null) {
      this.tooltip.request(this.tipTitle, this.tipBody);
    }
  }

  @Override
  public void whenClicked() {
    if (!this.isVisible() || !Input.isLeft()) {
      return;
    }
    Stage stage = this.getStage();
    if (!this.enabled) {
      Sfx.play(stage, Sfx.DENY, 40);
      return;
    }
    Sfx.play(stage, Sfx.CLICK, 70);
    if (this.action != null) {
      this.action.run();
    }
  }

  public String variant() {
    return this.variant;
  }
}
