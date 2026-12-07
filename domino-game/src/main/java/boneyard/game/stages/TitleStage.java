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
  /** The stones' shaders: their sheen follows the pointer, and now and then one glints. */
  private final java.util.List<org.openpatch.scratch.Shader> stones = new java.util.ArrayList<>();
  private final double[] glints = new double[STONE_ROWS.length * 2];
  private final Random random = new Random();
  private double nextGlint = 1.5;
  private double nextWisp;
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
    String tagline = I18n.t("title.tagline");
    this.add(new boneyard.game.ui.Panel("shade", 0, 58, boneyard.game.ui.TextWrap.width(tagline) + 28, 20));
    this.add(new Label(tagline, 0, 58, Style.TEXT, Style.BONE).withShadow());
    RunSave saved = RunSave.load();
    boolean fresh = saved == null && Session.profile.runsStarted == 0;
    Runnable newRun = () -> this.confirmNew(saved, () -> this.go(BagSelectStage::new));

    // one big button for the obvious next step
    if (saved != null) {
      this.add(new UiButton(I18n.t("title.continue"), 0, 22, 224, 30, "button_green",
          () -> this.go(() -> this.resume(saved))));
    } else {
      this.add(new UiButton(I18n.t("title.new"), 0, 22, 224, 30, "button_green", newRun));
    }

    // everything else in pairs below it
    java.util.List<UiButton> rest = new java.util.ArrayList<>();
    if (saved != null) {
      rest.add(new UiButton(I18n.t("title.new"), 0, 0, 110, 22, "button_blue", newRun));
    }
    rest.add(this.dailyButton(saved));
    rest.add(new UiButton(I18n.t("collection.title"), 0, 0, 110, 22, "button_blue",
        () -> this.go(CollectionStage::new)).withTooltip(this.tooltip, I18n.t("collection.title"),
        I18n.t("collection.tip")));
    rest.add(new UiButton(I18n.t("title.learn"), 0, 0, 110, 22, fresh ? "button_green" : "button_blue",
        () -> this.openLearn(saved)).withTooltip(this.tooltip, I18n.t("title.learn"), I18n.t("title.learn.tip")));
    for (int i = 0; i < rest.size(); i++) {
      boolean alone = i == rest.size() - 1 && i % 2 == 0;
      double x = alone ? 0 : i % 2 == 0 ? -57 : 57;
      UiButton button = rest.get(i);
      button.setPosition(x, -10 - (i / 2) * 28);
      this.add(button);
    }

    // the system things, small, at the bottom
    this.add(new UiButton(I18n.t("button.settings"), -56, -108, 104, 20, "button_blue",
        () -> this.go(() -> new SettingsStage(TitleStage::new))));
    this.add(new UiButton(I18n.t("title.quit"), 56, -108, 104, 20, () -> Window.getInstance().exit()));
    String records = I18n.t("title.records", Session.profile.bestHall, Style.number(Session.profile.bestPlay),
        Session.profile.runsWon);
    this.add(new boneyard.game.ui.Panel("shade", 0, -138, boneyard.game.ui.TextWrap.width(records) + 28, 20));
    this.add(new Label(records, 0, -138, Style.TEXT, Style.MUTED).withShadow());
    this.add(this.debugLabel);
    this.debugLabel.showText(Session.debug ? "debug" : "");
  }

  /** One run a day, the same for everyone. */
  private UiButton dailyButton(RunSave saved) {
    java.time.LocalDate today = java.time.LocalDate.now();
    Profile.RunRecord best = Session.profile.dailies.get(today.toString());
    String tip = I18n.t("daily.tip", I18n.t("bag." + Daily.bag(today).id() + ".name"), Daily.stake(today).depth())
        + "\n\n" + (best == null ? I18n.t("daily.none") : I18n.t("daily.best", best.hall(), Style.number(best.best())));
    return new UiButton(I18n.t("daily.title"), 0, 0, 110, 22, "button_blue", () -> this.confirmNew(saved, () -> {
      RunState run = Daily.start(today);
      Session.run = run;
      Session.daily = today;
      Session.profile.runsStarted++;
      Session.profile.save();
      Session.achievements.runStarted();
      RunSave.save(run, RunSave.Phase.KEEPSAKE);
      this.go(() -> new KeepsakeStage(run));
    })).withTooltip(this.tooltip, I18n.t("daily.title"), tip);
  }

  /** The two ways to learn, side by side: the guided first plot, or the rule pages. */
  private void openLearn(RunSave saved) {
    Overlay dialog = this.openOverlay(460, 196);
    dialog.title(I18n.t("title.learn"), 68, Style.BRASS_LIGHT);
    dialog.add(new UiButton(I18n.t("title.tutorial"), -110, 30, 190, 24, "button_green", () -> {
      this.closeOverlay();
      this.confirmNew(saved, this::startTutorial);
    }));
    dialog.paragraph(I18n.t("title.tutorial.short"), -110, 6, 196);
    dialog.add(new UiButton(I18n.t("title.howto"), 110, 30, 190, 24, "button_blue", () -> {
      this.closeOverlay();
      this.go(HowToStage::new);
    }));
    dialog.paragraph(I18n.t("title.howto.tip"), 110, 6, 196);
    dialog.button(I18n.t("button.back"), 0, -70, 120, this::closeOverlay);
  }

  /** The guided first plot; after it the run goes on like any other. */
  private void startTutorial() {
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

  /** Rows down each side: clear of the tagline and the screen edge. */
  private static final int[] STONE_ROWS = {-148, -96, -44, 8, 104, 152};

  /**
   * A few stones lying in the grass along both edges, one to a row so none lies on another, in
   * quarter turns only.
   */
  private void scatterStones() {
    Random random = new Random(7);
    for (int side = -1; side <= 1; side += 2) {
      for (int row : STONE_ROWS) {
        int low = random.nextInt(10);
        int high = low + random.nextInt(10 - low);
        Sprite stone = new Sprite();
        stone.addCostume("s", Assets.stone(THEMES[random.nextInt(THEMES.length)], low, high));
        stone.setPosition(side * (278 + random.nextInt(17) - 8), row + random.nextInt(9) - 4);
        stone.setDirection(random.nextInt(4) * 90);
        stone.disableHitbox();
        this.stones.add(stone.getShaders().add("stone", Assets.SHADER_STONE));
        this.add(stone);
      }
    }
  }

  @Override
  protected void tick() {
    double dt = 1 / 60.0;
    double mouseX = this.getMouseX() / (Style.WIDTH / 2.0);
    this.nextGlint -= dt;
    if (this.nextGlint <= 0 && !this.stones.isEmpty()) {
      this.glints[this.random.nextInt(this.stones.size())] = 1;
      this.nextGlint = 2 + this.random.nextDouble() * 3;
    }
    for (int i = 0; i < this.stones.size(); i++) {
      this.glints[i] *= 0.94;
      this.stones.get(i).set("light", mouseX, 0.0);
      this.stones.get(i).set("glow", this.glints[i] * (Session.settings.reduceFlashing ? 0.25 : 0.55));
    }
    if (Session.settings.reduceMotion) {
      return;
    }
    // soul lights rise out of the grass along the bottom and beside the stones
    this.nextWisp -= dt;
    if (this.nextWisp <= 0) {
      double x = this.random.nextBoolean()
          ? this.random.nextInt(560) - 280
          : (this.random.nextBoolean() ? -1 : 1) * (250 + this.random.nextInt(50));
      this.add(new boneyard.game.fx.Wisp(x, -175 + this.random.nextInt(60), Style.SOULS, this.random));
      this.nextWisp = 0.35 + this.random.nextDouble() * 0.5;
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
