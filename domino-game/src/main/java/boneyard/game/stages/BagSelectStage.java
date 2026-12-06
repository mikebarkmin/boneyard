package boneyard.game.stages;

import boneyard.core.content.BagType;
import boneyard.core.run.RunState;
import boneyard.core.run.SeedCode;
import boneyard.game.Clipboard;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Profile;
import boneyard.game.Session;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.TextWrap;
import boneyard.game.ui.UiButton;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;

/**
 * Choose the starting bag of a new run: five sets dug up from the boneyard, each carved from its
 * own material. Bags unlock as the player gets further. Below them the seed: empty for a random
 * run, or a code (or any word) typed or pasted in, to play a run someone shared.
 */
public class BagSelectStage extends BaseStage {

  private static final int MAX_SEED = 24;
  private static final double SEED_X = 49;
  private static final double SEED_Y = -162;
  private static final double SEED_WIDTH = 236;
  private final StringBuilder seed = new StringBuilder();
  private final Label seedText;

  public BagSelectStage() {
    super();
    boneyard.game.Music.play(boneyard.game.Music.TITLE);
    this.add(new Label(I18n.t("bags.title"), 0, 156, Style.TEXT_BIG, Style.BRASS_LIGHT).withShadow());
    BagType[] bags = BagType.values();
    for (int i = 0; i < bags.length; i++) {
      this.drawBag(bags[i], (i - 2) * 124);
    }
    this.add(new UiButton(I18n.t("button.back"), -236, SEED_Y, 100, 22, "button_blue", () -> this.go(TitleStage::new)));
    // the seed: type anywhere on this screen, Ctrl+V pastes
    this.add(new Label(I18n.t("bags.seed"), SEED_X - SEED_WIDTH / 2 - 12, SEED_Y, Style.TEXT, Style.MUTED,
        TextAlign.RIGHT, 0));
    this.add(new Panel("panel_dark", SEED_X, SEED_Y, SEED_WIDTH, 22));
    this.seedText = new Label("", SEED_X, SEED_Y, Style.TEXT, Style.BONE);
    this.add(this.seedText);
    this.add(new UiButton(I18n.t("bags.seed.paste"), 224, SEED_Y, 96, 22, "button_blue", () -> {
      this.seed.setLength(0);
      this.type(Clipboard.paste().trim());
    }));
    this.showSeed();
  }

  private void type(String text) {
    for (char c : text.toCharArray()) {
      if (this.seed.length() < MAX_SEED && (Character.isLetterOrDigit(c) || c == '-' || c == ' ')) {
        this.seed.append(Character.toUpperCase(c));
      }
    }
    this.showSeed();
  }

  private void showSeed() {
    boolean empty = this.seed.isEmpty();
    String shown = empty ? I18n.t("bags.seed.random") : this.seed + "_";
    if (!empty && TextWrap.width(shown) > SEED_WIDTH - 20) {
      // Keep the cursor visible while the complete seed remains in the input buffer.
      int start = 0;
      do {
        shown = "…" + this.seed.substring(++start) + "_";
      } while (TextWrap.width(shown) > SEED_WIDTH - 20);
    }
    this.seedText.showText(shown);
    this.seedText.setTextColor(empty ? Style.MUTED : Style.BONE);
  }

  @Override
  protected void tick() {
    BagType[] bags = BagType.values();
    for (int i = 0; i < bags.length; i++) {
      // the lore of the set, over the stones and the name of its card
      this.tooltip.requestIn((i - 2) * 124, 80, 118, 80, I18n.t("bag." + bags[i].id() + ".name"),
          I18n.t("bag." + bags[i].id() + ".lore"));
    }
    this.tooltip.requestIn(SEED_X, SEED_Y, SEED_WIDTH, 22, I18n.t("bags.seed"), I18n.t("bags.seed.tip"));
  }

  private void drawBag(BagType bag, double x) {
    boolean unlocked = Session.profile.isUnlocked(bag);
    this.add(new Panel("card", x, -7, 116, 280));
    for (int k = 0; k < 3; k++) {
      Sprite stone = new Sprite();
      int[][] faces = {{1, 3}, {5, 6}, {2, 4}};
      stone.addCostume("s", Assets.stone(bag.theme, faces[k][0], faces[k][1]));
      stone.setPosition(x + (k - 1) * 24, 96 + (k == 1 ? 6 : 0));
      stone.getShaders().add("stone", Assets.SHADER_STONE);
      stone.disableHitbox();
      if (!unlocked) {
        stone.setTransparency(70);
      }
      this.add(stone);
    }
    this.add(new Label(I18n.t("bag." + bag.id() + ".name"), x, 52, Style.TEXT, unlocked ? Style.BONE : Style.MUTED));
    this.add(new Label(unlocked ? I18n.t("bag." + bag.id() + ".desc")
        : I18n.t("bags.locked", Profile.unlockHall(bag)), x, 30, Style.TEXT, Style.MUTED, TextAlign.CENTER, 96));
    UiButton pick = new UiButton(I18n.t("bags.pick"), x, -126, 96, 22, "button_green", () -> {
      long seed = this.seed.toString().isBlank() ? SeedCode.random() : SeedCode.parse(this.seed.toString());
      RunState run = RunState.start(bag, seed);
      Session.run = run;
      Session.profile.runsStarted++;
      Session.profile.save();
      this.go(() -> new TableChoiceStage(run));
    });
    pick.setEnabled(unlocked);
    this.add(pick);
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE) {
      this.go(TitleStage::new);
    } else if (key == KeyCode.V && this.isKeyPressed(KeyCode.CTRL)) {
      this.seed.setLength(0);
      this.type(Clipboard.paste().trim());
    } else if (key == KeyCode.BACKSPACE && this.seed.length() > 0) {
      this.seed.setLength(this.seed.length() - 1);
      this.showSeed();
    } else if (key == KeyCode.MINUS || key == KeyCode.SUBTRACT) {
      this.type("-");
    } else if (key == KeyCode.SPACE) {
      this.type(" ");
    } else if (key.name().length() == 1) {
      this.type(key.name());                                  // A to Z
    } else if (key.name().startsWith("DIGIT_") || key.name().startsWith("NUMPAD_")) {
      this.type(key.name().substring(key.name().length() - 1));
    }
  }
}
