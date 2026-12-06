package boneyard.game.stages;

import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Session;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.UiButton;
import java.util.Random;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;

/** The title screen: the logo, stones scattered in the graveyard grass and the main menu. */
public class TitleStage extends BaseStage {

  private static final String[] THEMES = {"bone", "ebony", "gilded", "marrow", "ghost"};
  private final Label debugLabel = new Label("", -314, -170, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0);

  public TitleStage() {
    super();
    boneyard.game.Music.play(boneyard.game.Music.TITLE);
    this.scatterStones();
    Sprite logo = new Sprite();
    logo.addCostume("logo", Assets.ui("logo"));
    logo.setPosition(0, 104);
    logo.disableHitbox();
    logo.getShaders().add("logo", Assets.SHADER_LOGO);
    this.add(logo);
    this.add(new Label(I18n.t("title.tagline"), 0, 58, Style.TEXT, Style.BONE).withShadow());
    this.add(new UiButton(I18n.t("title.new"), 0, 20, 160, 26, "button_green",
        () -> this.go(BagSelectStage::new)));
    // the guided first plot; after it the run goes on like any other
    this.add(new UiButton(I18n.t("title.tutorial"), 0, -10, 160, 22, "button_blue", () -> this.go(() -> {
      boneyard.core.run.RunState run = boneyard.core.run.Tutorial.run();
      TableStage stage = new TableStage(run, boneyard.core.run.Tutorial.table(run));
      stage.startTutorial();
      return stage;
    })).withTooltip(this.tooltip, I18n.t("title.tutorial"), I18n.t("title.tutorial.tip")));
    this.add(new UiButton(I18n.t("title.howto"), 0, -36, 160, 22, "button_blue",
        () -> this.go(HowToStage::new)));
    this.add(new UiButton(I18n.t("button.settings"), 0, -62, 160, 22, "button_blue",
        () -> this.go(() -> new SettingsStage(TitleStage::new))));
    this.add(new UiButton(I18n.t("title.quit"), 0, -88, 160, 22, () -> Window.getInstance().exit()));
    this.add(new Label(I18n.t("title.records", Session.profile.bestHall, Style.number(Session.profile.bestPlay),
        Session.profile.runsWon), 0, -104, Style.TEXT, Style.MUTED).withShadow());
    this.add(new Label(I18n.t("title.credits"), 0, -168, Style.TEXT, Style.MUTED).withShadow());
    this.add(this.debugLabel);
    this.debugLabel.showText(Session.debug ? "debug" : "");
  }

  /** A few stones lying in the grass at the edges, in quarter turns only. */
  private void scatterStones() {
    Random random = new Random(7);
    for (int i = 0; i < 14; i++) {
      double x;
      double y;
      do {
        x = random.nextInt(600) - 300;
        y = random.nextInt(320) - 160;
      } while (Math.abs(x) < 250 || y > 30 && y < 86);   // not on the logo, menu or tagline
      int low = random.nextInt(10);
      int high = low + random.nextInt(10 - low);
      Sprite stone = new Sprite();
      stone.addCostume("s", Assets.stone(THEMES[random.nextInt(THEMES.length)], low, high));
      stone.setPosition(x, y);
      stone.setDirection(random.nextInt(4) * 90);
      stone.disableHitbox();
      stone.getShaders().add("stone", Assets.SHADER_STONE);
      this.add(stone);
    }
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.F12) {
      Session.debug = !Session.debug;
      this.debugLabel.showText(Session.debug ? "debug" : "");
    }
    if (key == KeyCode.G && Session.debug) {
      this.go(ShaderGalleryStage::new);
    }
  }
}
