package boneyard.game.stages;

import boneyard.core.content.HouseRule;
import boneyard.core.run.RunState;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.ui.IconSlot;
import boneyard.game.ui.Label;
import boneyard.game.ui.UiButton;
import boneyard.game.view.BoardStyle;
import java.util.List;

/**
 * After a boss: it leaves three relics behind, its own among them. A run holds one relic at a
 * time, in its own slot; taking a new one gives up the old. So every beaten boss asks whether to
 * keep what the build has or take what the boss left.
 */
public class RelicStage extends BaseStage {

  private final RunState run;

  public RelicStage(RunState run) {
    super();
    boneyard.game.Music.play(boneyard.game.Music.BOSS);
    this.run = run;
    this.background.setStyle(BoardStyle.of(run.currentBoss()));
    this.add(new Label(I18n.t("relic.title", Names.boss(run.currentBoss())), 0, 158, Style.TEXT_BIG,
        Style.BRASS_LIGHT).fitWidth(600).withShadow());
    this.add(new Label(I18n.t(run.relic() == null ? "relic.text" : "relic.text.swap"), 0, 134, Style.TEXT,
        Style.BONE).withShadow());
    List<HouseRule> choices = run.relicChoices();
    for (int i = 0; i < choices.size(); i++) {
      HouseRule relic = choices.get(i);
      Session.profile.seenRelics.add(relic.id());
      ChoiceCards.relic(this, relic, (i - (choices.size() - 1) / 2.0) * ChoiceCards.STEP, -16,
          I18n.t(run.relic() == null ? "relic.take" : "relic.swap"), () -> this.take(relic));
    }
    HouseRule held = run.relic();
    if (held != null) {
      this.add(new Label(I18n.t("relic.held"), -250, -150, Style.TEXT, Style.MUTED));
      IconSlot slot = new IconSlot(this.tooltip, -194, -150);
      slot.setIcon(Assets.rule(held.id()));
      slot.setInfo(Names.rule(held), Names.ruleDesc(held));
      this.add(slot);
    }
    this.add(new UiButton(I18n.t(held == null ? "relic.none" : "relic.keep"), 0, -150, 180, 22, "button_blue",
        () -> this.take(null)));
    Session.profile.save();
  }

  private void take(HouseRule relic) {
    this.run.takeRelic(relic);
    if (relic != null) {
      Sfx.play(this, Sfx.BUY, 100);
      Session.achievements.relicTaken();
    }
    this.go(() -> new ShopStage(this.run));
  }
}
