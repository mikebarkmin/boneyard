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
 * (title and body), and a brass label paints the title over the corresponding lines. In the same
 * way an accent label can paint the body's first line in a colour of its own (a charm's rarity).
 */
public final class Tooltip {

  private static final double WIDTH = 272;
  private static final double PADDING = 8;
  private static final double EDGE = 6;

  private final Stage stage;
  private final Text box = new Text("", 0, 0, WIDTH);
  private final Label title = new Label("", 0, 0, Style.TEXT, Style.BRASS_LIGHT, TextAlign.LEFT,
      WIDTH - 2 * PADDING);
  /** Paints the body's first line again, in {@link #wantedAccent}. */
  private final Label accent = new Label("", 0, 0, Style.TEXT, Style.BONE, TextAlign.LEFT, WIDTH - 2 * PADDING);
  private String wantedTitle;
  private String wantedBody;
  private Color wantedAccent;
  private Color shownAccent;
  /** How far down the accent line's centre lies below the box's top edge. */
  private double accentDrop;
  private boolean requested;
  private double width;
  private double height;
  private double halfLine;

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
    this.accent.onLayer(Layer.UI);
    stage.add(this.box);
    stage.add(this.title);
    stage.add(this.accent);
    this.hide();
  }

  /** Asks for the tooltip when the pointer is inside a rectangle (centre x, y; size w, h). */
  public void requestIn(double x, double y, double w, double h, String title, String body) {
    this.requestIn(x, y, w, h, title, body, null);
  }

  /** As above; {@code accent} colours the body's first line (null: no colour of its own). */
  public void requestIn(double x, double y, double w, double h, String title, String body, Color accent) {
    double mx = this.stage.getMouseX();
    double my = this.stage.getMouseY();
    if (Math.abs(mx - x) <= w / 2 && Math.abs(my - y) <= h / 2) {
      this.request(title, body, accent);
    }
  }

  public void request(String title, String body) {
    this.request(title, body, null);
  }

  /** @param accent the colour of the body's first line (a charm's rarity), or null */
  public void request(String title, String body, Color accent) {
    this.wantedTitle = title;
    this.wantedBody = body;
    this.wantedAccent = accent;
    this.requested = true;
  }

  public void update() {
    if (!this.requested) {
      this.hide();
      return;
    }
    this.requested = false;
    String heading = this.wantedTitle == null ? "" : this.wantedTitle;
    String body = this.wantedBody == null ? "" : this.wantedBody;
    String text = heading.isEmpty() || body.isEmpty() ? heading + body : heading + "\n" + body;
    String accentLine = this.wantedAccent == null || body.isEmpty() ? "" : body.split("\n", 2)[0];
    if (!text.equals(this.box.getText()) || !heading.equals(this.title.getText())
        || !accentLine.equals(this.accent.getText()) || this.wantedAccent != this.shownAccent) {
      var layout = TextWrap.layout(text, Style.TEXT, WIDTH - 2 * PADDING);
      this.width = layout.width() + 2 * PADDING;
      this.height = layout.height() + 2 * PADDING;
      this.halfLine = (layout.font().ascent(layout.size()) + layout.font().descent(layout.size())) / 2;
      this.box.showText(text);
      this.title.showText(heading);
      this.accent.showText(accentLine);
      this.shownAccent = this.wantedAccent;
      if (this.wantedAccent != null) {
        this.accent.setTextColor(this.wantedAccent);
        // the body starts on the line after the title's last one: as many lines down as the title has
        int titleLines = heading.isEmpty() ? 0
            : TextWrap.layout(heading, Style.TEXT, WIDTH - 2 * PADDING).lines().size();
        double pitch = layout.lines().size() > 1
            ? layout.lines().get(1).baseline() - layout.lines().get(0).baseline() : 0;
        this.accentDrop = PADDING + this.halfLine + titleLines * pitch;
      }
    }
    double mx = this.stage.getMouseX();
    double my = this.stage.getMouseY();
    double rightEdge = Style.WIDTH / 2.0 - EDGE;
    double left = mx + 10;
    if (left + this.width > rightEdge) {
      left = mx - 10 - this.width;
    }
    left = Math.clamp(left, -rightEdge, rightEdge - this.width);

    double topEdge = Style.HEIGHT / 2.0 - EDGE;
    double bottom = my + 8;
    if (bottom + this.height > topEdge) {
      bottom = my - 8 - this.height;
    }
    bottom = Math.max(-topEdge, Math.min(bottom, topEdge - this.height));
    this.box.setPosition(Math.round(left), Math.round(bottom));
    this.title.setPosition(Math.round(left) + PADDING,
        Math.round(bottom) + this.height - PADDING - this.halfLine);
    this.accent.setPosition(Math.round(left) + PADDING, Math.round(bottom) + this.height - this.accentDrop);
    this.box.show();
    this.title.show();
    if (accentLine.isEmpty()) {
      this.accent.hide();
    } else {
      this.accent.show();
    }
    // above every other text, overlays included
    this.box.goToFrontLayer();
    this.title.goToFrontLayer();
    this.accent.goToFrontLayer();
  }

  public void hide() {
    this.box.hide();
    this.title.hide();
    this.accent.hide();
  }
}
