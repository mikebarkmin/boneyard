package boneyard.game.stages;

import boneyard.core.run.RunState;
import boneyard.core.run.RunStats;
import boneyard.game.I18n;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.UiButton;
import org.openpatch.scratch.TextAlign;

/** The end of a run, won or lost, with its numbers. */
public class GameOverStage extends BaseStage {

  private int ticks;
  private final boolean won;

  /**
   * @param won the last boss was just beaten (then the run can go on in endless mode); false when
   *     a table was lost, which may also be the end of an endless run
   */
  public GameOverStage(RunState run, boolean won) {
    super();
    boneyard.game.Music.play(boneyard.game.Music.TITLE);
    this.won = won;
    Session.run = null;
    boolean endlessOver = !won && run.isEndless();
    this.add(new Panel(0, 0, 420, 320));
    String key = won ? "over.won" : endlessOver ? "over.endless" : "over.lost";
    this.add(new Label(I18n.t(key), 0, 132, Style.TEXT_BIG, won || endlessOver ? Style.BRASS_LIGHT : Style.BAD));
    this.add(new Label(I18n.t(key + ".text", run.hall()), 0, 108, Style.TEXT, Style.BONE,
        TextAlign.CENTER, 300));
    RunStats stats = run.stats();
    String[][] rows = {
        {I18n.t("over.hall"), run.isEndless() ? Integer.toString(run.hall()) : run.hall() + " / " + RunState.HALLS},
        {I18n.t("over.tables"), Integer.toString(stats.tablesWon())},
        {I18n.t("over.bosses"), Integer.toString(stats.bossesBeaten())},
        {I18n.t("over.best"), Style.number(stats.bestPlay())},
        {I18n.t("over.total"), Style.number(stats.totalScore())},
        {I18n.t("over.stones"), Integer.toString(stats.stonesPlaced())},
        {I18n.t("over.bag"), I18n.t("bag." + run.bagType().id() + ".name")},
        {I18n.t("over.seed"), boneyard.core.run.SeedCode.format(run.seed())}};
    double y = 70;
    // the seed can be copied and shared: the same code gives the same run
    this.add(new boneyard.game.ui.UiButton(I18n.t("seed.copy.short"), 194, 70 - 20 * (rows.length - 1), 70, 18,
        "button_blue", () -> boneyard.game.Clipboard.copy(boneyard.core.run.SeedCode.format(run.seed()))));
    for (String[] row : rows) {
      this.add(new Label(row[0], -130, y, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0));
      this.add(new Label(row[1], 130, y, Style.TEXT, Style.BONE, TextAlign.RIGHT, 0));
      y -= 20;
    }
    if (won && !run.isEndless()) {
      // keep digging: the run goes on, past the King, ever deeper
      this.add(new UiButton(I18n.t("over.endless.go"), -136, -130, 124, 24, "button_green", () -> {
        run.continueEndless();
        Session.run = run;
        this.go(() -> new ShopStage(run));
      }).withTooltip(this.tooltip, I18n.t("over.endless.go"), I18n.t("over.endless.tip")));
      this.add(new UiButton(I18n.t("over.again"), 0, -130, 124, 24, "button_blue", () -> this.go(BagSelectStage::new)));
      this.add(new UiButton(I18n.t("over.title"), 136, -130, 124, 24, "button_blue", () -> this.go(TitleStage::new)));
    } else {
      this.add(new UiButton(I18n.t("over.again"), -68, -130, 124, 24, "button_green",
          () -> this.go(BagSelectStage::new)));
      this.add(new UiButton(I18n.t("over.title"), 68, -130, 124, 24, "button_blue", () -> this.go(TitleStage::new)));
    }
  }

  @Override
  protected void tick() {
    this.ticks++;
    if (this.won && this.ticks % 40 == 1 && this.ticks < 600) {
      double x = (Math.random() - 0.5) * 560;
      double y = (Math.random() - 0.2) * 260;
      this.fx.sparks(x, y, this.ticks % 80 == 1 ? Style.BRASS_LIGHT : Style.SOULS, 30);
      Sfx.play(this, Sfx.CLACK2, 40);
    }
  }
}
