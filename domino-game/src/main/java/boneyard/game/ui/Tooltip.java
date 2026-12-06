package boneyard.game.ui;

import boneyard.game.Style;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.TextStyle;

/**
 * One tooltip per stage. Anything under the pointer calls {@link #request} every tick; the stage
 * calls {@link #update()} once per tick, which shows the last request near the pointer or hides
 * the tooltip when nothing asked for it.
 *
 * <p>Scratch for Java draws texts above sprites, so a tooltip made of a panel sprite would show
 * other texts through it. Instead the whole tooltip is one text in {@link TextStyle#BOX} style
 * (title and body), and a second, brass text paints the title over its first line.
 */
public final class Tooltip {

  private static final double WIDTH = 230;
  /** The pixel font's line height at {@link Style#TEXT}, and the box's padding (Text.PADDING). */
  private static final double LINE = 20;
  private static final double PADDING = 8;
  /** From a plain text's position (the middle of its first line) up to the top of that line. */
  private static final double HALF_LINE = 10;

  private final Stage stage;
  private final Text box = new Text("", 0, 0, 0);
  private final Label title = new Label("", 0, 0, Style.TEXT, Style.BRASS_LIGHT, TextAlign.LEFT, 0);
  private String wantedTitle;
  private String wantedBody;
  private boolean requested;
  private String shown;
  private java.util.List<String> lines = java.util.List.of("");

  public Tooltip(Stage stage) {
    this.stage = stage;
    this.box.setStyle(TextStyle.BOX);
    this.box.setAlign(TextAlign.LEFT);
    this.box.setTextSize(Style.TEXT);
    this.box.setTextColor(Style.BONE);
    this.box.setBackgroundColor(new Color(38, 28, 51));
    this.box.setStrokeColor(Style.BRASS);
    this.box.setLayer(Layer.UI);
    this.title.onLayer(Layer.UI);
    stage.add(this.box);
    stage.add(this.title);
    this.hide();
  }

  /** Asks for the tooltip when the pointer is inside a rectangle (centre x, y; size w, h). */
  public void requestIn(double x, double y, double w, double h, String title, String body) {
    double mx = this.stage.getMouseX();
    double my = this.stage.getMouseY();
    if (Math.abs(mx - x) <= w / 2 && Math.abs(my - y) <= h / 2) {
      this.request(title, body);
    }
  }

  public void request(String title, String body) {
    this.wantedTitle = title;
    this.wantedBody = body;
    this.requested = true;
  }

  public void update() {
    if (!this.requested) {
      this.hide();
      return;
    }
    this.requested = false;
    String t = this.wantedTitle == null ? "" : this.wantedTitle;
    String b = this.wantedBody == null || this.wantedBody.isEmpty() ? "" : "\n" + this.wantedBody;
    String text = t + b;
    if (!text.equals(this.shown)) {
      // wrap here, with the font's real widths: then the number of lines is known exactly
      this.shown = text;
      this.lines = TextWrap.lines(text, WIDTH - 2 * PADDING);
      this.box.showText(String.join("\n", this.lines));
      this.title.showText(this.lines.get(0));
    }
    // a box stands on its bottom edge: put it above and to the right of the pointer, inside the stage
    double height = this.lines.size() * LINE + 2 * PADDING;
    double mx = this.stage.getMouseX();
    double my = this.stage.getMouseY();
    double left = mx + 10;
    if (left + WIDTH > Style.WIDTH / 2.0 - 2) {
      left = mx - 10 - WIDTH;
    }
    double bottom = my + 8;
    bottom = Math.min(bottom, Style.HEIGHT / 2.0 - height - 2);
    bottom = Math.max(bottom, -Style.HEIGHT / 2.0 + 2);
    left = Math.round(left);
    bottom = Math.round(bottom);
    this.box.setPosition(left, bottom);
    this.title.setPosition(left + PADDING, bottom + height - PADDING - HALF_LINE);
    this.box.show();
    this.title.show();
    // above every other text, overlays included
    this.box.goToFrontLayer();
    this.title.goToFrontLayer();
  }

  public void hide() {
    this.box.hide();
    this.title.hide();
  }
}
