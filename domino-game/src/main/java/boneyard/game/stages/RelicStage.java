package boneyard.game.stages;

import boneyard.core.content.Boss;
import boneyard.core.content.HouseRule;
import boneyard.core.run.RunState;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Music;
import boneyard.game.Names;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.TextWrap;
import boneyard.game.ui.UiButton;
import boneyard.game.view.BoardStyle;
import java.util.List;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;

/**
 * After a boss: it leaves three relics behind, its own among them. A run holds one relic at a
 * time, in its own slot; taking a new one gives up the old. So every beaten boss asks whether to
 * keep what the build has or take what the boss left.
 */
public class RelicStage extends BaseStage {

  private static final double EQUIPPED_MIN_HEIGHT = 56;
  private static final double EQUIPPED_TEXT_WIDTH = 368;
  private static final double EQUIPPED_TEXT_PADDING = 6;

  private final RunState run;

  public RelicStage(RunState run) {
    super();
    this.run = run;
    Boss boss = run.currentBoss();
    Music.playPlot(boss);
    this.background.setStyle(BoardStyle.of(boss));
    this.add(new Label(I18n.t("relic.title", Names.boss(boss)), 0, 158, Style.TEXT_BIG,
        Style.BRASS_LIGHT).fitWidth(600).withShadow());
    this.add(new Label(I18n.t(run.relic() == null ? "relic.text" : "relic.text.swap"), 0, 134, Style.TEXT,
        Style.BONE).withShadow());
    this.add(new Label(I18n.t("relic.level.tip"), 0, 115, Style.TEXT, Style.MUTED).fitWidth(604).withShadow());
    HouseRule held = run.relic();
    double cardInset = held == null ? 0 : this.showEquipped(held);
    List<HouseRule> choices = run.relicChoices();
    for (int i = 0; i < choices.size(); i++) {
      HouseRule relic = choices.get(i);
      Session.profile.seenRelics.add(relic.id());
      ChoiceCards.relic(this, relic, (i - (choices.size() - 1) / 2.0) * ChoiceCards.STEP, -6, cardInset,
          I18n.t(held == null ? "relic.take" : "relic.swap"), () -> this.take(relic));
    }
    if (held == null) {
      this.add(new UiButton(I18n.t("relic.none"), 0, -150, 180, 22, "button_blue", () -> this.take(null)));
    }
    Session.profile.save();
  }

  /** Returns the extra space to reserve below the choice cards. */
  private double showEquipped(HouseRule held) {
    String title = I18n.t("relic.held", Names.rule(held));
    String description = Names.ruleDesc(held);
    var titleLayout = TextWrap.layout(title, Style.TEXT, EQUIPPED_TEXT_WIDTH);
    var descriptionLayout = TextWrap.layout(description, Style.TEXT, EQUIPPED_TEXT_WIDTH);
    double textHeight = titleLayout.height() + descriptionLayout.height();
    double height = Math.max(EQUIPPED_MIN_HEIGHT, textHeight + 2 * EQUIPPED_TEXT_PADDING);
    double center = -173 + height / 2;
    double lineHeight = titleLayout.font().lineHeight(titleLayout.size());
    // Wrapped labels anchor on the first line's center and grow downward.
    double titleY = center + (textHeight - lineHeight) / 2;
    this.add(new Panel(0, center, 610, height));
    Sprite icon = new Sprite();
    icon.addCostume("relic", Assets.rule(held.id()));
    icon.setPosition(-276, center);
    icon.disableHitbox();
    this.add(icon);
    this.add(new Label(title, -249, titleY, Style.TEXT, Style.BRASS_LIGHT, TextAlign.LEFT, EQUIPPED_TEXT_WIDTH));
    this.add(new Label(description, -249, titleY - titleLayout.height(),
        Style.TEXT, Style.BONE, TextAlign.LEFT, EQUIPPED_TEXT_WIDTH));
    this.add(new UiButton(I18n.t("relic.keep"), 213, center, 154, 24, "button_green", () -> this.take(null)));
    return height - EQUIPPED_MIN_HEIGHT;
  }

  private void take(HouseRule relic) {
    this.run.takeRelic(relic);
    if (relic != null) {
      Sfx.play(this, Sfx.BUY, 100);
      Session.achievements.relicTaken();
    }
    this.go(ShopStage.enter(this.run));
  }

  @Override
  public void whenKeyPressed(org.openpatch.scratch.KeyCode key) {
    this.escapeToPause(key, this.run, () -> new RelicStage(this.run));
  }
}
