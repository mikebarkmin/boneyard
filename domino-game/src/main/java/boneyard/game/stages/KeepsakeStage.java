package boneyard.game.stages;

import boneyard.core.run.RunState;
import boneyard.core.run.ShopItem;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.RunSave;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.UiButton;
import java.util.List;
import org.openpatch.scratch.KeyCode;

/**
 * The start of a run: Ossa gives one of three keepsakes for the road, a charm, a tool or a flash
 * sheet worth two levels. The first step of a build is the player's choice.
 */
public class KeepsakeStage extends BaseStage {

  private final RunState run;

  public KeepsakeStage(RunState run) {
    super();
    boneyard.game.Music.play(boneyard.game.Music.STUDIO);
    this.run = run;
    this.background.setStyle(boneyard.game.view.BoardStyle.STUDIO);
    this.add(new Label(I18n.t("keepsake.title"), 0, 158, Style.TEXT_BIG, Style.BRASS_LIGHT).withShadow());
    this.add(new Label(I18n.t("keepsake.text"), 0, 134, Style.TEXT, Style.BONE).withShadow());
    String where = I18n.t("bag." + run.bagType().id() + ".name")
        + (run.stake().depth() > 0 ? "  ·  " + Names.stake(run.stake()) : "")
        + (Session.daily != null ? "  ·  " + I18n.t("daily.title") : "");
    this.add(new Label(where, 0, 116, Style.TEXT, Style.MUTED).withShadow());
    List<ShopItem> gifts = run.keepsakes();
    for (int i = 0; i < gifts.size(); i++) {
      ShopItem gift = gifts.get(i);
      if (gift instanceof ShopItem.RuleItem r) {
        Session.profile.seenRules.add(r.rule().id());
      } else if (gift instanceof ShopItem.ToolItem t) {
        Session.profile.seenTools.add(t.tool().id());
      }
      ChoiceCards.keepsake(this, run, gift, (i - (gifts.size() - 1) / 2.0) * ChoiceCards.STEP, -16, () -> this.take(gift));
    }
    this.add(new UiButton(I18n.t("keepsake.none"), 0, -150, 160, 22, "button_blue", () -> this.take(null)));
  }

  private void take(ShopItem gift) {
    this.run.takeKeepsake(gift);
    RunSave.save(this.run, RunSave.Phase.CHOICE);
    Sfx.play(this, gift == null ? Sfx.CLICK : Sfx.BUY, 90);
    Session.profile.save();
    this.go(() -> new TableChoiceStage(this.run));
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE) {
      this.take(null);
    }
  }
}
