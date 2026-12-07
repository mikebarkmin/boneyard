package boneyard.game.ui;

import boneyard.game.Assets;
import boneyard.game.Names;
import boneyard.game.Style;
import org.openpatch.scratch.Sprite;

/**
 * A slot that shows an icon (a house rule, a tool, a boss) or an empty frame. Icons are drawn at
 * their real size, so pixels stay square. It shows a tooltip on hover and can run an action on
 * click (the action can ask {@link Input} which button).
 */
public class IconSlot extends Sprite {

  private final Tooltip tooltip;
  private final Sprite frame = new Sprite();
  /** A charm's tier, II to IV, as a numeral in the lower right corner (nothing for tier I). */
  private final Label tier;
  private String title;
  private String body;
  private Runnable action;
  private double wiggle;
  private final double baseX;
  private final double baseY;

  public IconSlot(Tooltip tooltip, double x, double y) {
    this.tooltip = tooltip;
    this.baseX = x;
    this.baseY = y;
    this.addCostume("empty", Assets.ui("slot"));
    this.setPosition(x, y);
    this.frame.addCostume("select", Assets.ui("select"));
    this.frame.setPosition(x, y);
    this.frame.disableHitbox();
    this.frame.hide();
    this.tier = new Label("", x + 11, y - 11, Style.TEXT, Style.BONE).withShadow();
  }

  @Override
  public void whenAddedToStage() {
    this.getStage().add(this.frame);
    this.getStage().add(this.tier);
  }

  @Override
  public void whenRemovedFromStage() {
    this.frame.remove();
    this.tier.remove();
  }

  /** Shows a charm's tier: a numeral from tier II on, in the tier's colour. 0 or 1 shows none. */
  public void setTier(int tier) {
    this.tier.showText(tier > 1 ? Names.tier(tier) : "");
    this.tier.setTextColor(Style.tier(tier));
  }

  /** Shows an icon picture (or the empty frame for null). */
  public void setIcon(String path) {
    if (path == null) {
      this.switchCostume("empty");
      return;
    }
    this.addCostume(path, path);
    this.switchCostume(path);
  }

  public void setInfo(String title, String body) {
    this.title = title;
    this.body = body;
  }

  public void setAction(Runnable action) {
    this.action = action;
  }

  /** A little hop, when the slot's rule fires during scoring. */
  public void wiggle() {
    this.wiggle = 1;
  }

  @Override
  public void whenClicked() {
    if (this.action != null && this.isVisible()) {
      this.action.run();
    }
  }

  @Override
  public void run() {
    boolean over = this.title != null && this.isVisible() && this.isTouchingMousePointer();
    if (over) {
      this.tooltip.request(this.title, this.body);
    }
    if (over && this.action != null) {
      this.frame.show();
    } else {
      this.frame.hide();
    }
    if (this.wiggle > 0.01) {
      this.wiggle *= 0.85;
      // whole pixels only: a hop up and down, never a rotation (that would smear pixel art)
      this.setPosition(this.baseX, this.baseY + Math.round(Math.abs(Math.sin(this.wiggle * 9)) * 4 * this.wiggle));
    } else {
      this.setPosition(this.baseX, this.baseY);
    }
    this.tier.setPosition(this.getX() + 11, this.getY() - 11);
    if (this.isVisible() != this.tier.isVisible()) {
      if (this.isVisible()) {
        this.tier.show();
      } else {
        this.tier.hide();
      }
    }
  }
}
