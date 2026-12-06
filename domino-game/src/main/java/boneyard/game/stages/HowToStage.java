package boneyard.game.stages;

import boneyard.game.I18n;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.UiButton;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.TextAlign;

/** A short how-to-play page, in pages of text. */
public class HowToStage extends BaseStage {

  private static final int PAGES = 4;
  private final Label heading;
  private final Label body;
  private final Label pageLabel;
  private int page;

  public HowToStage() {
    super();
    boneyard.game.Music.play(boneyard.game.Music.TITLE);
    this.add(new Panel(0, 0, 600, 340));
    this.heading = new Label("", 0, 144, Style.TEXT_BIG, Style.BRASS_LIGHT);
    this.body = new Label("", -284, 112, Style.TEXT, Style.BONE, TextAlign.LEFT, 568);
    this.pageLabel = new Label("", 0, -122, Style.TEXT, Style.MUTED);
    this.add(this.heading);
    this.add(this.body);
    this.add(this.pageLabel);
    this.add(new UiButton(I18n.t("howto.prev"), -160, -148, 110, 22, "button_blue", () -> this.turn(-1)));
    this.add(new UiButton(I18n.t("howto.next"), 160, -148, 110, 22, "button_blue", () -> this.turn(1)));
    this.add(new UiButton(I18n.t("over.title"), 0, -148, 110, 22, "button_green", () -> this.go(TitleStage::new)));
    this.show();
  }

  private void turn(int by) {
    this.page = Math.floorMod(this.page + by, PAGES);
    this.show();
  }

  private void show() {
    this.heading.showText(I18n.t("howto." + this.page + ".title"));
    this.body.showText(I18n.t("howto." + this.page + ".text"));
    this.pageLabel.showText((this.page + 1) + " / " + PAGES);
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    switch (key) {
      case RIGHT -> this.turn(1);
      case LEFT -> this.turn(-1);
      case ESCAPE -> this.go(TitleStage::new);
      default -> { }
    }
  }
}
