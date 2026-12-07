package boneyard.game.stages;

import boneyard.game.I18n;
import boneyard.game.Session;
import boneyard.game.Settings;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Overlay;
import boneyard.game.ui.Panel;
import boneyard.game.ui.UiButton;
import java.util.function.Function;
import java.util.function.Supplier;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;

/**
 * Settings: language, effects quality and the accessibility switches. Every change is saved at
 * once. Each row is a label and a button that cycles through the values.
 */
public class SettingsStage extends BaseStage {

  private static final String[] CREDITS = {"code", "art", "icons", "font", "sound", "music"};

  private final Supplier<? extends Stage> back;
  private double rowY = 108;

  public SettingsStage(Supplier<? extends Stage> back) {
    super();
    this.back = back;
    this.add(new Panel(0, 0, 432, 340));
    this.add(new Label(I18n.t("settings.title"), 0, 144, Style.TEXT_BIG, Style.BRASS_LIGHT));
    Settings s = Session.settings;
    this.row("settings.language", st -> I18n.t("lang." + st.language), st -> {
      st.language = st.language.equals("en") ? "de" : "en";
      I18n.setLanguage(st.language);
      // rebuild the screen so every text is in the new language
      this.go(() -> new SettingsStage(this.back));
    });
    this.row("settings.quality", st -> I18n.t("quality." + st.quality), st -> st.quality = (st.quality + 1) % 3);
    this.row("settings.motion", st -> onOff(st.reduceMotion), st -> st.reduceMotion = !st.reduceMotion);
    this.row("settings.flashing", st -> onOff(st.reduceFlashing), st -> st.reduceFlashing = !st.reduceFlashing);
    this.row("settings.shake", st -> onOff(st.screenShake), st -> st.screenShake = !st.screenShake);
    this.row("settings.speed", st -> Style.factor(st.animationSpeed), st -> st.animationSpeed =
        st.animationSpeed >= 2 ? 1 : st.animationSpeed + 0.5);
    this.row("settings.sound", st -> (int) st.soundVolume + "%", st -> {
      st.soundVolume = st.soundVolume >= 100 ? 0 : st.soundVolume + 20;
      Window.getInstance().setSoundVolume(st.soundVolume);
    });
    this.row("settings.music", st -> (int) st.musicVolume + "%", st -> {
      st.musicVolume = st.musicVolume >= 100 ? 0 : st.musicVolume + 20;
      Window.getInstance().setMusicVolume(st.musicVolume);
    });
    this.row("settings.fullscreen", st -> onOff(st.fullScreen), st -> {
      st.fullScreen = !st.fullScreen;
      Window.getInstance().setFullScreen(st.fullScreen);
    });
    this.add(new Label(I18n.t("settings.note"), 0, -121, Style.TEXT, Style.MUTED));
    this.add(new UiButton(I18n.t("button.back"), -66, -144, 120, 24, "button_green", this::leave));
    this.add(new UiButton(I18n.t("credits.title"), 66, -144, 120, 24, "button_blue", this::openCredits));
    s.save();
  }

  private static String onOff(boolean value) {
    return I18n.t(value ? "settings.on" : "settings.off");
  }

  private void row(String key, Function<Settings, String> value, java.util.function.Consumer<Settings> change) {
    double y = this.rowY;
    this.add(new Label(I18n.t(key), -6, y, Style.TEXT, Style.BONE, TextAlign.RIGHT, 0));
    UiButton button = new UiButton(value.apply(Session.settings), 84, y, 150, 20, "button_blue", null);
    button.setAction(() -> {
      change.accept(Session.settings);
      Session.settings.save();
      button.setText(value.apply(Session.settings));
    });
    this.add(button);
    this.rowY -= 24;
  }

  /** Who made what: a heading on the left, the names on the right. */
  private void openCredits() {
    Overlay dialog = this.openOverlay(460, 236);
    dialog.title(I18n.t("credits.title"), 90, Style.BRASS_LIGHT);
    double y = 56;
    for (String key : CREDITS) {
      dialog.add(new Label(I18n.t("credits." + key), -80, y, Style.TEXT, Style.BRASS_LIGHT, TextAlign.RIGHT, 0));
      dialog.add(new Label(I18n.t("credits." + key + ".by"), -68, y, Style.TEXT, Style.BONE, TextAlign.LEFT, 0));
      y -= 22;
    }
    dialog.button(I18n.t("button.back"), 0, -90, 120, this::closeOverlay);
  }

  private void leave() {
    Session.settings.save();
    this.go(this.back);
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE && this.isOverlayOpen()) {
      this.closeOverlay();
    } else if (key == KeyCode.ESCAPE) {
      this.leave();
    }
  }
}
