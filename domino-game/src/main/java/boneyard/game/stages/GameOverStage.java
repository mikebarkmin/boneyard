package boneyard.game.stages;

import boneyard.core.content.HouseRule;
import boneyard.core.run.RunState;
import boneyard.core.run.RunStats;
import boneyard.core.run.TableOffer;
import boneyard.core.run.TableState;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.RunSave;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Overlay;
import boneyard.game.ui.Panel;
import boneyard.game.ui.UiButton;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.TextAlign;

/** The end of a run, won or lost, with its numbers. */
public class GameOverStage extends BaseStage {

  private int ticks;
  private final boolean won;
  private final TableOffer failedOffer;

  /**
   * @param won the last boss was just beaten (then the run can go on in endless mode); false when
   *     a table was lost, which may also be the end of an endless run
   */
  public GameOverStage(RunState run, boolean won) {
    this(run, won, true);
  }

  GameOverStage(RunState run, boolean won, boolean record) {
    this(run, won, record, null);
  }

  GameOverStage(TableState lostTable) {
    this(lostTable.run(), false, true, lostTable);
  }

  private GameOverStage(RunState run, boolean won, boolean record, TableState lostTable) {
    super();
    boneyard.game.Music.play(boneyard.game.Music.TITLE);
    this.won = won;
    this.failedOffer = lostTable == null ? null : lostTable.offer();
    Session.run = null;
    boolean endlessOver = !won && run.isEndless();
    // the run goes into the history; a win opens the next depth for its bag
    java.time.LocalDate daily = Session.daily;
    if (record) {
      Session.profile.recordRun(run, daily);
      if (daily != null) {
        Session.achievements.dailyFinished();
      }
      if (won) {
        RunSave.save(run, RunSave.Phase.WON);
      } else {
        RunSave.clear();
      }
    }
    this.add(new Panel(0, 0, 600, 320));
    String key = won ? "over.won" : endlessOver ? "over.endless" : "over.lost";
    this.add(new Label(I18n.t(key), 0, 132, Style.TEXT_BIG, won || endlessOver ? Style.BRASS_LIGHT : Style.BAD));
    this.add(new Label(I18n.t(key + ".text", run.hall()), 0, 108, Style.TEXT, Style.BONE,
        TextAlign.CENTER, 560));
    RunStats stats = run.stats();
    String[][] rows = {
        {I18n.t("over.hall"), run.isEndless() ? Integer.toString(run.hall()) : run.hall() + " / " + RunState.HALLS},
        {I18n.t("over.tables"), Integer.toString(stats.tablesWon())},
        {I18n.t("over.bosses"), Integer.toString(stats.bossesBeaten())},
        {I18n.t("over.best"), Style.number(stats.bestPlay())},
        {I18n.t("over.total"), Style.number(stats.totalScore())},
        {I18n.t("over.stones"), Integer.toString(stats.stonesPlaced())},
        {I18n.t("over.bag"), I18n.t("bag." + run.bagType().id() + ".name")},
        {I18n.t("over.depth"), daily != null ? I18n.t("daily.title") + " · " + run.stake().depth()
            : Integer.toString(run.stake().depth())},
        {I18n.t("over.seed"), boneyard.core.run.SeedCode.format(run.seed())}};
    double y = 80;
    // the seed can be copied and shared: the same code gives the same run
    UiButton copy = new UiButton(I18n.t("seed.copy.short"), 0, 80 - 19 * (rows.length - 1), 60, 18,
        "button_blue", () -> boneyard.game.Clipboard.copy(boneyard.core.run.SeedCode.format(run.seed())));
    copy.setPosition(-38 + copy.getWidth() / 2, copy.getY());   // grows to the right, away from the seed
    this.add(copy);
    for (String[] row : rows) {
      this.add(new Label(row[0], -276, y, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0));
      this.add(new Label(row[1], -44, y, Style.TEXT, Style.BONE, TextAlign.RIGHT, 0));
      y -= 19;
    }
    List<String> earned = this.earned(run, won);
    if (lostTable == null) {
      this.drawEarned(earned);
    } else {
      this.drawLoss(lostTable);
      if (!earned.isEmpty()) {
        this.add(new UiButton(I18n.t("over.earned"), 211, -130, 130, 24, "button",
            () -> this.showEarned(earned, 0)));
      }
    }
    if (won && !run.isEndless()) {
      // keep digging: the run goes on, past the King, ever deeper
      this.add(new UiButton(I18n.t("over.endless.go"), -136, -130, 124, 24, "button_green", () -> {
        run.continueEndless();
        Session.run = run;
        this.go(ShopStage.enter(run));
      }).withTooltip(this.tooltip, I18n.t("over.endless.go"), I18n.t("over.endless.tip")));
      this.add(new UiButton(I18n.t("over.again"), 0, -130, 124, 24, "button_blue", () -> this.go(BagSelectStage::new)));
      this.add(new UiButton(I18n.t("over.title"), 136, -130, 124, 24, "button_blue", () -> {
        RunSave.clear();
        this.go(TitleStage::new);
      }));
    } else {
      this.add(new UiButton(I18n.t("over.again"), -68, -130, 124, 24, "button_green",
          () -> this.go(BagSelectStage::new)));
      this.add(new UiButton(I18n.t("over.title"), 68, -130, 124, 24, "button_blue", () -> this.go(TitleStage::new)));
    }
  }

  private List<String> earned(RunState run, boolean won) {
    List<String> fresh = Session.achievements.takeFresh();
    List<String> lines = new ArrayList<>();
    if (won && Session.daily == null && !run.stake().isDeepest()
        && Session.profile.deepestOpen(run.bagType()).depth() > run.stake().depth()) {
      lines.add(I18n.t("over.depth.open", run.stake().depth() + 1, I18n.t("bag." + run.bagType().id() + ".name")));
    }
    for (String ach : fresh) {
      lines.add("+ " + I18n.t("ach." + ach + ".name"));
      for (String content : boneyard.core.content.Unlocks.unlockedBy(ach)) {
        lines.add("   " + I18n.t("over.unlocked", Names.content(content)));
      }
    }
    return lines;
  }

  private void drawEarned(List<String> lines) {
    this.add(new Label(I18n.t("over.earned"), 150, 80, Style.TEXT, Style.BRASS_LIGHT));
    List<String> visible = lines.isEmpty() ? List.of(I18n.t("over.earned.none")) : lines;
    double y = 58;
    for (String line : visible.subList(0, Math.min(visible.size(), 9))) {
      this.add(new Label(line, 22, y, Style.TEXT, line.startsWith("+") ? Style.BONE : Style.SOULS,
          TextAlign.LEFT, 0).fitWidth(264));
      y -= 19;
    }
  }

  private void showEarned(List<String> lines, int page) {
    Overlay overlay = this.openOverlay(546, 298);
    overlay.title(I18n.t("over.earned"), 117, Style.BRASS_LIGHT);
    int start = page * 20;
    int size = Math.min(20, lines.size() - start);
    int rows = (size + 1) / 2;
    for (int i = 0; i < size; i++) {
      String line = lines.get(start + i);
      double x = i < rows ? -252 : 7;
      double y = 88 - 16 * (i % rows);
      overlay.add(new Label(line, x, y, Style.TEXT, line.startsWith("+") ? Style.BONE : Style.SOULS,
          TextAlign.LEFT, 0).fitWidth(246));
    }
    overlay.button(I18n.t("button.continue"), 0, -117, 132, this::closeOverlay);
    if (page > 0) {
      overlay.button("<", -94, -117, 24, () -> this.showEarned(lines, page - 1));
    }
    if (start + size < lines.size()) {
      overlay.button(">", 94, -117, 24, () -> this.showEarned(lines, page + 1));
    }
  }

  private void drawLoss(TableState table) {
    TableOffer offer = table.offer();
    String plot = I18n.t("table.kind." + offer.kind().name());
    this.add(new Label(I18n.t("over.recap.plot"), 150, 80, Style.TEXT, Style.BRASS_LIGHT));
    this.add(new Label(plot + " · " + ruleName(offer), 150, 60, Style.TEXT, Style.BONE).fitWidth(264));
    this.add(new Label(I18n.t("over.recap.score", Style.number(table.score()), Style.number(table.target())), 150, 34,
        Style.TEXT_BIG, Style.BONE).fitWidth(264));
    this.add(new Label(I18n.t("over.recap.shortfall", Style.number(Math.max(0, table.target() - table.score()))),
        150, 9, Style.TEXT, Style.BAD));
    this.add(new Label(I18n.t("over.recap.loadout"), 150, -15, Style.TEXT, Style.BRASS_LIGHT));
    double y = -34;
    for (HouseRule charm : table.run().rules()) {
      this.add(new Label(Names.rule(charm), 150, y, Style.TEXT, Style.BONE));
      y -= 15;
    }
    HouseRule relic = table.run().relic();
    if (relic != null) {
      this.add(new Label(I18n.t("over.recap.relic", Names.rule(relic)), 150, y, Style.TEXT, Style.SOULS));
    } else if (table.run().rules().isEmpty()) {
      this.add(new Label(I18n.t("over.recap.empty"), 150, y, Style.TEXT, Style.MUTED));
    }
  }

  private static String ruleName(TableOffer offer) {
    return offer.boss() == null ? Names.modifier(offer.modifier()) : Names.boss(offer.boss());
  }

  @Override
  protected void tick() {
    if (this.failedOffer != null && !this.isOverlayOpen()) {
      TableOffer offer = this.failedOffer;
      String detail = offer.boss() == null ? Names.modifierDesc(offer.modifier()) : Names.bossDesc(offer.boss());
      this.tooltip.requestIn(150, 60, 264, 22, ruleName(offer), detail);
    }
    this.ticks++;
    if (this.won && this.ticks % 40 == 1 && this.ticks < 600) {
      double x = (Math.random() - 0.5) * 560;
      double y = (Math.random() - 0.2) * 260;
      this.fx.sparks(x, y, this.ticks % 80 == 1 ? Style.BRASS_LIGHT : Style.SOULS, 30);
      Sfx.play(this, Sfx.CLACK2, 40);
    }
  }
}
