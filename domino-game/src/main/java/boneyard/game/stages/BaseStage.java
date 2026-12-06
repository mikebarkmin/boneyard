package boneyard.game.stages;

import boneyard.game.Assets;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.fx.Background;
import boneyard.game.fx.ScreenFx;
import boneyard.game.ui.Input;
import boneyard.game.ui.Overlay;
import boneyard.game.ui.Tooltip;
import java.util.function.Supplier;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Transition;
import org.openpatch.scratch.Window;

/**
 * What every screen of the game has: a background, a tooltip, screen effects, sounds, at most one
 * modal overlay, and a transition to the next screen.
 */
public abstract class BaseStage extends Stage {

  private static Transition wipe;

  protected final Background background;
  protected final Tooltip tooltip;
  protected final ScreenFx fx;
  private Overlay overlay;
  /** The debug tour shows a tooltip without a pointer: title and body. */
  String[] tourTooltip;

  protected BaseStage() {
    Sfx.register(this);
    this.background = new Background();
    this.add(this.background);
    this.tooltip = new Tooltip(this);
    this.fx = new ScreenFx(this);
  }

  @Override
  public final void run() {
    if (this.isOverlayOpen()) {
      this.overlay.hover(this.tooltip);
    }
    if (this.tourTooltip != null) {
      this.tooltip.request(this.tourTooltip[0], this.tourTooltip[1]);
    }
    this.tooltip.update();
    this.fx.update();
    Session.steam.tick();
    this.tick();
  }

  /** Per-tick code of a screen. */
  protected void tick() {}

  @Override
  public void whenMouseClicked(MouseCode button) {
    Input.pressed(button);
  }

  /** Switches to another screen with the falling-dominoes transition. */
  protected void go(Supplier<? extends Stage> next) {
    Window window = Window.getInstance();
    if (window.isTransitioning()) {
      return;
    }
    if (Session.settings.reduceMotion) {
      window.transitionToStage(next, Transition.FADE, 0.35);
      return;
    }
    if (wipe == null) {
      wipe = Transition.fromShader(Assets.SHADER_WIPE);
    }
    window.transitionToStage(next, wipe, 0.85);
  }

  /** Opens a modal window (closing an open one first). */
  Overlay openOverlay(double width, double height) {
    this.closeOverlay();
    this.overlay = new Overlay(this, width, height);
    return this.overlay;
  }

  void closeOverlay() {
    if (this.overlay != null) {
      this.overlay.close();
      this.overlay = null;
    }
  }

  protected boolean isOverlayOpen() {
    return this.overlay != null && this.overlay.isOpen();
  }
}
