package boneyard.game.stages;

import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.fx.Background;
import boneyard.game.fx.ScreenFx;
import boneyard.game.ui.Input;
import boneyard.game.ui.Overlay;
import boneyard.game.ui.Tooltip;
import java.util.function.Supplier;
import org.openpatch.scratch.KeyCode;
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

  /**
   * Escape on a screen between tables (the shop, the next plot, a relic, an event): closes an open
   * window, else opens the pause menu. The table has its own menu (TableStage#showMenu).
   *
   * @param self builds this screen again, for the way back from the settings
   * @return whether the key was Escape
   */
  protected boolean escapeToPause(KeyCode key, boneyard.core.run.RunState run, Supplier<? extends Stage> self) {
    if (key != KeyCode.ESCAPE) {
      return false;
    }
    if (this.isOverlayOpen()) {
      this.closeOverlay();
    } else {
      this.openPause(run, self);
    }
    return true;
  }

  /**
   * The pause menu between tables: resume, the settings, back to the title screen (the run is
   * saved on every one of these screens, so "Continue run" picks it up again), and the seed.
   */
  void openPause(boneyard.core.run.RunState run, Supplier<? extends Stage> self) {
    Overlay o = this.openOverlay(224, 222);
    o.title(I18n.t("menu.title"), 84, Style.BRASS_LIGHT);
    o.button(I18n.t("button.resume"), 0, 44, 150, this::closeOverlay);
    o.button(I18n.t("button.settings"), 0, 18, 150, () -> this.go(() -> new SettingsStage(self)));
    o.button(I18n.t("menu.main"), 0, -8, 150, () -> this.go(TitleStage::new));
    String code = boneyard.core.run.SeedCode.format(run.seed());
    o.label(I18n.t("menu.seed", code), 0, -38, Style.TEXT, Style.MUTED);
    o.button(I18n.t("seed.copy"), 0, -62, 164, () -> boneyard.game.Clipboard.copy(code));
  }
}
