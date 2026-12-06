package boneyard.game.ui;

import boneyard.game.Assets;
import org.openpatch.scratch.Sprite;

/**
 * A little padlock in the corner of a shop card: closed, the offer is held through rerolls and into
 * the next visit; open, it goes with the next reroll. Hover shows what it does, a click flips it.
 */
public final class LockToggle extends Sprite {

  private final Tooltip tooltip;
  private final Runnable action;
  private final String title;
  private final String body;

  public LockToggle(Tooltip tooltip, double x, double y, boolean closed, String title, String body, Runnable action) {
    this.tooltip = tooltip;
    this.action = action;
    this.title = title;
    this.body = body;
    this.addCostume("open", Assets.ui("lock_open"));
    this.addCostume("closed", Assets.ui("lock_closed"));
    this.switchCostume(closed ? "closed" : "open");
    this.setPosition(x, y);
  }

  @Override
  public void whenClicked() {
    this.action.run();
  }

  @Override
  public void run() {
    boolean over = this.isTouchingMousePointer();
    // a closed lock is always bright; an open one only shows itself fully under the pointer
    this.setTransparency(over || "closed".equals(this.getCurrentCostumeName()) ? 0 : 45);
    if (over) {
      this.tooltip.request(this.title, this.body);
    }
  }
}
