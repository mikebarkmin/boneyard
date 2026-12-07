package boneyard.game.stages;

import boneyard.core.content.Boss;
import boneyard.core.content.Layouts;
import boneyard.core.content.TableModifier;
import boneyard.core.run.RunState;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableOffer;
import boneyard.core.run.TableState;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.RunSave;
import boneyard.game.Session;
import boneyard.game.Style;
import boneyard.game.ui.IconSlot;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.SoulCount;
import boneyard.game.ui.UiButton;
import boneyard.game.view.BoardStyle;
import java.util.List;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;

/**
 * Before each table: choose one of two tables (a plain one and one with a twist), or face the
 * hall's boss. Shows the hall progress, the score lines, the rewards and a map of each grid.
 */
public class TableChoiceStage extends BaseStage {

  private static final double CARD_Y = -36;

  private final RunState run;

  public TableChoiceStage(RunState run) {
    super();
    this.fx.relicAura(boneyard.game.view.BoardStyle.ofRelic(run.relic()));
    boneyard.game.Music.play(boneyard.game.Music.CRYPT);
    this.run = run;
    Session.run = run;
    boolean boss = run.step() == TableKind.BOSS;
    if (boss) {
      this.background.setStyle(BoardStyle.of(run.currentBoss()));
    }
    this.add(new Label(run.isEndless() ? I18n.t("choice.title.endless", run.hall())
        : I18n.t("choice.title", run.hall(), RunState.HALLS), 0, 156, Style.TEXT_BIG, Style.BRASS_LIGHT).withShadow());
    this.add(new Label(I18n.t(boss ? "choice.boss" : "choice.pick"), 0, 130, Style.TEXT, Style.BONE).withShadow());
    this.drawProgress();

    List<TableOffer> offers = run.offers();
    if (offers.size() == 1) {
      this.drawOffer(offers.get(0), 0);
    } else {
      this.drawOffer(offers.get(0), -108);
      this.drawOffer(offers.get(1), 108);
    }
    // the left side: souls and bag; the right side: this hall's boss
    SoulCount souls = new SoulCount(-267, 40, Style.TEXT_BIG).fitWidth(88);
    souls.setValue(run.souls());
    this.add(souls);
    this.add(new Label(I18n.t("choice.bag", run.bag().size()), -267, 14, Style.TEXT, Style.MUTED).withShadow());
    Session.profile.seenBosses.add(run.currentBoss().id());
    if (run.stake().depth() > 0) {
      this.add(new Label(Names.stake(run.stake()), -267, -14, Style.TEXT, Style.MULT, TextAlign.CENTER, 100)
          .withShadow());
    }
    if (!boss) {
      Boss next = run.currentBoss();
      this.add(new Label(I18n.t("choice.upcoming"), 267, 84, Style.TEXT, Style.MUTED).withShadow());
      IconSlot portrait = new IconSlot(this.tooltip, 267, 40);
      portrait.setIcon(Assets.boss(next.id()));
      portrait.setInfo(Names.boss(next), Names.bossDesc(next));
      this.add(portrait);
      this.add(new Label(Names.boss(next), 267, -4, Style.TEXT, Style.BAD, TextAlign.CENTER, 86).withShadow());
    }
  }

  /**
   * Eight halls of three tables: done ones green, the current one bright, bosses bigger. In
   * endless mode the strip shows the last eight crypts, the current one at the right.
   */
  private void drawProgress() {
    int offset = this.run.isEndless() ? this.run.hall() - RunState.HALLS : 0;
    for (int h = 1 + offset; h <= RunState.HALLS + offset; h++) {
      for (int k = 0; k < 3; k++) {
        double x = Math.round((h - offset - 4.5) * 44 + (k - 1) * 10);
        Sprite dot = new Sprite();
        dot.addCostume("dot", Assets.ui("white"));
        dot.setPosition(x, 110);
        boolean done = h < this.run.hall() || h == this.run.hall() && k < this.run.step().ordinal();
        boolean now = h == this.run.hall() && k == this.run.step().ordinal();
        dot.setSize(now || k == 2 ? 200 : 100);
        dot.setTint(now ? Style.BRASS_LIGHT : done ? Style.GOOD : k == 2 ? Style.BAD : Style.MUTED);
        dot.setTransparency(done || now ? 0 : 40);
        dot.disableHitbox();
        this.add(dot);
      }
    }
  }

  private void drawOffer(TableOffer offer, double x) {
    double y = CARD_Y;
    Boss boss = offer.boss();
    double width = boss == null ? 204 : 394;
    this.add(new Panel("card", x, y, width, 244));
    String title = boss != null ? Names.boss(boss) : I18n.t("table.kind." + offer.kind().name());
    this.add(new Label(title, x, y + 104, Style.TEXT, boss != null ? Style.BAD : Style.BRASS_LIGHT));
    String desc;
    if (boss != null) {
      IconSlot portrait = new IconSlot(this.tooltip, x, y + 60);
      portrait.setIcon(Assets.boss(boss.id()));
      portrait.setSize(50);
      this.add(portrait);
      desc = Names.bossDesc(boss);
    } else {
      TableModifier m = offer.modifier();
      this.add(new Label(m == TableModifier.PLAIN ? I18n.t("mod.plain.name") : Names.modifier(m), x, y + 84,
          Style.TEXT, Style.BONE));
      desc = m == TableModifier.PLAIN ? I18n.t("table.plain") : Names.modifierDesc(m);
      this.drawMap(offer, x, y + 48);
    }
    this.add(new Label(desc, x, y + 19, Style.TEXT, Style.MUTED, TextAlign.CENTER, width - 24));
    this.add(new Label(I18n.t("table.target"), x - 50, y - 56, Style.TEXT, Style.MUTED));
    // a boss table has its line twice
    String target = Style.number(offer.target());
    this.add(new Label(boss != null ? I18n.t("choice.target.boss", boss.lines(), target) : target, x - 50, y - 79,
        Style.TEXT_BIG, Style.BRASS)
        .fitWidth(88));
    this.add(new Label(I18n.t("choice.reward"), x + 50, y - 56, Style.TEXT, Style.MUTED));
    SoulCount reward = new SoulCount(x + 50, y - 79, Style.TEXT_BIG).withPrefix("+").fitWidth(88);
    reward.setValue(offer.reward());
    this.add(reward);
    this.add(new UiButton(I18n.t(boss != null ? "choice.face" : "choice.play"), x, y - 103, 158, 22,
        boss != null ? "button" : "button_green", () -> {
          TableState table = this.run.startTable(offer);
          RunSave.save(table, false, null);
          this.go(() -> new TableStage(this.run, table));
        }));
  }

  /** A small map of the grid: one 4 px square per cell, walls dark, the ground's own cells in colour. */
  private void drawMap(TableOffer offer, double x, double y) {
    String[] rows = offer.layout();
    double cell = 5;
    for (int r = 0; r < rows.length; r++) {
      for (int c = 0; c < rows[r].length(); c++) {
        char ch = rows[r].charAt(c);
        boolean wall = ch == '#' || offer.modifier() == TableModifier.WALLED
            && Layouts.PILLARS[r].charAt(c) == '#';
        Sprite s = new Sprite();
        s.addCostume("c", Assets.ui("white"));
        s.setPosition(x + Math.round((c - (rows[r].length() - 1) / 2.0) * cell),
            y - Math.round((r - (rows.length - 1) / 2.0) * cell));
        s.setTint(wall ? Style.INK : switch (ch) {
          case '+' -> Style.MULT;
          case '$' -> Style.SOULS;
          case '2' -> Style.POINTS;
          case '?' -> Style.BRASS_LIGHT;
          default -> Style.FELT.withBrightness(60);
        });
        s.disableHitbox();
        this.add(s);
      }
    }
  }

  @Override
  public void whenKeyPressed(org.openpatch.scratch.KeyCode key) {
    this.escapeToPause(key, this.run, () -> new TableChoiceStage(this.run));
  }
}
