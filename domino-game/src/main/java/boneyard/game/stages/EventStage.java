package boneyard.game.stages;

import boneyard.core.content.GraveEvent;
import boneyard.core.content.ToolType;
import boneyard.core.model.Inlay;
import boneyard.core.run.RunState;
import boneyard.core.scoring.Pattern;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.RunSave;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.SoulCount;
import boneyard.game.ui.UiButton;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;

/**
 * Something met on the way to the next plot: a picture, a few lines, two choices and a way past.
 * After the choice the screen says what happened, then the run goes on to the choice of plot.
 */
public class EventStage extends BaseStage {

  private final RunState run;
  private final GraveEvent event;
  private final List<UiButton> buttons = new ArrayList<>();
  private final SoulCount souls;

  public EventStage(RunState run) {
    super();
    boneyard.game.Music.play(boneyard.game.Music.CRYPT);
    this.run = run;
    this.event = run.event();
    Session.profile.seenEvents.add(this.event.id());
    Session.profile.save();
    Session.achievements.eventMet();
    this.add(new Panel(0, -4, 520, 344));
    Sprite picture = new Sprite();
    picture.addCostume("scene", Assets.event(this.event.id()));
    picture.setPosition(0, 104);
    picture.disableHitbox();
    this.add(picture);
    this.add(new Label(Names.event(this.event), 0, 56, Style.TEXT_BIG, Style.BRASS_LIGHT).withShadow());
    this.add(new Label(I18n.t("event." + this.event.id() + ".text"), 0, 24, Style.TEXT, Style.BONE,
        TextAlign.CENTER, 470));
    this.souls = new SoulCount(214, 150, Style.TEXT).fitWidth(70);
    this.souls.setValue(run.souls());
    this.add(this.souls);
    List<String> options = this.event.options();
    for (int i = 0; i < options.size(); i++) {
      final int option = i;
      String key = "event." + this.event.id() + "." + options.get(i);
      UiButton b = new UiButton(I18n.t(key), 0, -40 - i * 28, 360, 24, "button_green", () -> this.choose(option));
      b.withTooltip(this.tooltip, I18n.t(key), I18n.t(key + ".desc"));
      b.setEnabled(this.event.canChoose(i, run));
      this.buttons.add(b);
      this.add(b);
    }
    UiButton past = new UiButton(I18n.t("event.leave"), 0, -112, 200, 22, "button_blue", () -> this.choose(-1));
    this.buttons.add(past);
    this.add(past);
  }

  private void choose(int option) {
    GraveEvent.Outcome outcome = this.run.resolveEvent(option);
    RunSave.save(this.run, RunSave.Phase.CHOICE);
    for (UiButton b : this.buttons) {
      b.hide();
    }
    if (outcome == null) {
      this.go(() -> new TableChoiceStage(this.run));
      return;
    }
    Sfx.play(this, outcome.key().endsWith("lose") ? Sfx.DENY : Sfx.BUY, 90);
    this.fx.sparks(0, -60, Style.SOULS, 30);
    this.souls.setValue(this.run.souls());
    boolean bad = outcome.key().endsWith("lose");
    this.add(new Label(text(this.event, outcome), 0, -60, Style.TEXT, bad ? Style.BAD : Style.SOULS,
        TextAlign.CENTER, 460));
    this.add(new UiButton(I18n.t("button.continue"), 0, -128, 160, 24, "button_green",
        () -> this.go(() -> new TableChoiceStage(this.run))));
  }

  /** @return the outcome's text, its values turned into names */
  static String text(GraveEvent event, GraveEvent.Outcome outcome) {
    Object[] args = outcome.args().clone();
    for (int i = 0; i < args.length; i++) {
      if (args[i] instanceof Inlay inlay) {
        args[i] = Names.inlay(inlay);
      } else if (args[i] instanceof String s) {
        args[i] = switch (outcome.key()) {
          case "pray.done" -> Names.pattern(Pattern.valueOf(s));
          case "tool.done" -> Names.tool(ToolType.valueOf(s.toUpperCase()));
          case "follow.done" -> I18n.t("rule." + s + ".name");
          default -> s;
        };
      }
    }
    return I18n.t("event." + event.id() + "." + outcome.key(), args);
  }

  @Override
  public void whenKeyPressed(org.openpatch.scratch.KeyCode key) {
    this.escapeToPause(key, this.run, () -> new EventStage(this.run));
  }
}
