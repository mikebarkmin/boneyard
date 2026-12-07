package boneyard.game.stages;

import boneyard.core.run.Daily;
import boneyard.core.run.RunState;
import boneyard.game.Assets;
import boneyard.game.Profile;
import boneyard.game.I18n;
import boneyard.game.RunSave;
import boneyard.game.Session;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Overlay;
import boneyard.game.ui.UiButton;
import java.util.Random;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;
import org.openpatch.scratch.Window;

/** The title screen: the logo, stones scattered in the graveyard grass and the main menu. */
public class TitleStage extends BaseStage {

  private static final String[] THEMES = {"bone", "ebony", "gilded", "marrow", "ghost"};
  private final Label debugLabel = new Label("", -304, -160, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0);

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
    RunSave saved = RunSave.load();
    if (saved != null) {
      this.add(new UiButton(I18n.t("title.continue"), -84, 26, 160, 26, "button_green",
          () -> this.go(() -> this.resume(saved))));
    }
    this.add(new UiButton(I18n.t("title.new"), saved == null ? 0 : 84, 26, 160, 26,
        saved == null ? "button_green" : "button_blue",
        () -> this.confirmNew(saved, () -> this.go(BagSelectStage::new))));
    // one run a day, the same for everyone
    java.time.LocalDate today = java.time.LocalDate.now();
    Profile.RunRecord best = Session.profile.dailies.get(today.toString());
    String dailyTip = I18n.t("daily.tip", I18n.t("bag." + Daily.bag(today).id() + ".name"), Daily.stake(today).depth())
        + "\n\n" + (best == null ? I18n.t("daily.none") : I18n.t("daily.best", best.hall(), Style.number(best.best())));
    this.add(new UiButton(I18n.t("daily.title"), 0, -2, 160, 22, "button_blue", () -> this.confirmNew(saved, () -> {
      RunState run = Daily.start(today);
      Session.run = run;
      Session.daily = today;
      Session.profile.runsStarted++;
      Session.profile.save();
      Session.achievements.runStarted();
      RunSave.save(run, RunSave.Phase.KEEPSAKE);
      this.go(() -> new KeepsakeStage(run));
    })).withTooltip(this.tooltip, I18n.t("daily.title"), dailyTip));
    this.add(new UiButton(I18n.t("collection.title"), 0, -26, 160, 22, "button_blue",
        () -> this.go(CollectionStage::new)).withTooltip(this.tooltip, I18n.t("collection.title"),
        I18n.t("collection.tip")));
    // the guided first plot; after it the run goes on like any other
    this.add(new UiButton(I18n.t("title.tutorial"), 0, -50, 160, 22, "button_blue", () -> this.confirmNew(saved, () -> {
      RunState run = boneyard.core.run.Tutorial.run();
      Session.daily = null;
      Session.run = run;
      var table = boneyard.core.run.Tutorial.table(run);
      RunSave.save(table, true, null);
      this.go(() -> {
        TableStage stage = new TableStage(run, table);
        stage.startTutorial();
        return stage;
      });
    })).withTooltip(this.tooltip, I18n.t("title.tutorial"), I18n.t("title.tutorial.tip")));
    this.add(new UiButton(I18n.t("title.howto"), 0, -74, 160, 22, "button_blue",
        () -> this.go(HowToStage::new)));
    this.add(new UiButton(I18n.t("button.settings"), 0, -98, 160, 22, "button_blue",
        () -> this.go(() -> new SettingsStage(TitleStage::new))));
    this.add(new UiButton(I18n.t("title.quit"), 0, -122, 160, 22, () -> Window.getInstance().exit()));
    this.add(new Label(I18n.t("title.records", Session.profile.bestHall, Style.number(Session.profile.bestPlay),
        Session.profile.runsWon), 0, -146, Style.TEXT, Style.MUTED).withShadow());
    this.add(new Label(I18n.t("title.credits"), 0, -166, Style.TEXT, Style.MUTED).withShadow());
    this.add(this.debugLabel);
    this.debugLabel.showText(Session.debug ? "debug" : "");
  }

  private BaseStage resume(RunSave save) {
    RunState run = save.run();
    Session.run = run;
    Session.daily = save.daily();
    return switch (save.phase()) {
      case KEEPSAKE -> new KeepsakeStage(run);
      case CHOICE -> new TableChoiceStage(run);
      case TABLE -> TableStage.restore(save);
      case RELIC -> new RelicStage(run);
      case SHOP -> new ShopStage(run, save.shop());
      case EVENT -> new EventStage(run);
      case WON -> new GameOverStage(run, true, false);
    };
  }

  private void confirmNew(RunSave saved, Runnable start) {
    if (saved == null) {
      start.run();
      return;
    }
    Overlay dialog = this.openOverlay(390, 142);
    dialog.title(I18n.t("title.replace"), 40, Style.BRASS_LIGHT);
    dialog.paragraph(I18n.t("title.replace.text"), 0, 10, 350);
    dialog.button(I18n.t("button.back"), -85, -42, 142, this::closeOverlay);
    dialog.button(I18n.t("button.continue"), 85, -42, 142, () -> {
      this.closeOverlay();
      start.run();
    });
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
    if (this.isOverlayOpen()) {
      if (key == KeyCode.ESCAPE) {
        this.closeOverlay();
      }
      return;
    }
    if (key == KeyCode.F12) {
      Session.debug = !Session.debug;
      this.debugLabel.showText(Session.debug ? "debug" : "");
    }
    if (key == KeyCode.G && Session.debug) {
      this.go(ShaderGalleryStage::new);
    }
  }
}
