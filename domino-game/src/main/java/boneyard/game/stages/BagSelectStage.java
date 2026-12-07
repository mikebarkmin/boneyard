package boneyard.game.stages;

import boneyard.core.content.BagType;
import boneyard.core.content.Stake;
import boneyard.core.run.RunState;
import boneyard.core.run.SeedCode;
import boneyard.game.Assets;
import boneyard.game.Clipboard;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.Profile;
import boneyard.game.RunSave;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Panel;
import boneyard.game.ui.TextWrap;
import boneyard.game.ui.UiButton;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;

/**
 * Choose the starting bag of a new run, how deep to dig, and the seed. Eight sets dug up from the
 * boneyard, each carved from its own material, in two rows; they unlock as the player gets
 * further. Below them the depth: winning with a bag opens the next depth for it. At the bottom the
 * seed: empty for a random run, or a code (or any word) typed or pasted in, to play a run someone
 * shared.
 */
public class BagSelectStage extends BaseStage {

  private static final int MAX_SEED = 24;
  private static final double CARD_W = 150;
  private static final double CARD_H = 104;
  private static final double[] ROW_Y = {82, -28};
  private static final double SEED_X = -40;
  private static final double SEED_Y = -162;
  private static final double SEED_WIDTH = 200;
  private static final double DEPTH_Y = -102;

  private final StringBuilder seed = new StringBuilder();
  private final Label seedText;
  private final List<Panel> cards = new ArrayList<>();
  private final List<Label> names = new ArrayList<>();
  private final Label depthLabel;
  private final Label depthDesc;
  private final UiButton deeper;
  private final UiButton shallower;
  private final UiButton dig;
  private BagType bag = BagType.BONE;
  private Stake stake = Stake.SURFACE;

  public BagSelectStage() {
    super();
    boneyard.game.Music.play(boneyard.game.Music.TITLE);
    this.add(new Label(I18n.t("bags.title"), 0, 158, Style.TEXT_BIG, Style.BRASS_LIGHT).withShadow());
    BagType[] bags = BagType.values();
    for (int i = 0; i < bags.length; i++) {
      this.drawBag(bags[i], cardX(i), ROW_Y[i / 4]);
    }
    // the depth: how deep the grave is dug
    this.add(new Panel("panel_dark", 0, DEPTH_Y - 6, 470, 46));
    Sprite spade = new Sprite();
    spade.addCostume("depth", Assets.badge("depth"));
    spade.setPosition(-212, DEPTH_Y - 6);
    spade.disableHitbox();
    this.add(spade);
    this.shallower = new UiButton("<", -172, DEPTH_Y + 4, 24, 20, "button_blue", () -> this.changeDepth(-1));
    this.deeper = new UiButton(">", 172, DEPTH_Y + 4, 24, 20, "button_blue", () -> this.changeDepth(1));
    this.depthLabel = new Label("", 0, DEPTH_Y + 4, Style.TEXT, Style.BRASS_LIGHT).fitWidth(300);
    this.depthDesc = new Label("", 0, DEPTH_Y - 15, Style.TEXT, Style.MUTED).fitWidth(420);
    this.add(this.shallower);
    this.add(this.deeper);
    this.add(this.depthLabel);
    this.add(this.depthDesc);

    this.add(new UiButton(I18n.t("button.back"), -258, SEED_Y, 92, 22, "button_blue", () -> this.go(TitleStage::new)));
    // the seed: type anywhere on this screen, Ctrl+V pastes
    this.add(new Label(I18n.t("bags.seed"), SEED_X - SEED_WIDTH / 2 - 8, SEED_Y, Style.TEXT, Style.MUTED,
        TextAlign.RIGHT, 0));
    this.add(new Panel("panel_dark", SEED_X, SEED_Y, SEED_WIDTH, 22));
    this.seedText = new Label("", SEED_X, SEED_Y, Style.TEXT, Style.BONE);
    this.add(this.seedText);
    this.add(new UiButton(I18n.t("bags.seed.paste"), 118, SEED_Y, 72, 22, "button_blue", () -> {
      this.seed.setLength(0);
      this.type(Clipboard.paste().trim());
    }));
    this.dig = new UiButton(I18n.t("bags.dig"), 238, SEED_Y, 116, 26, "button_green", this::start);
    this.add(this.dig);
    this.select(BagType.BONE);
    this.showSeed();
  }

  private static double cardX(int index) {
    return (index % 4 - 1.5) * (CARD_W + 6);
  }

  private void select(BagType bag) {
    if (!Session.profile.isUnlocked(bag)) {
      Sfx.play(this, Sfx.DENY, 50);
      return;
    }
    this.bag = bag;
    BagType[] bags = BagType.values();
    for (int i = 0; i < this.cards.size(); i++) {
      this.cards.get(i).switchCostume(bags[i] == bag ? "card_hover" : "card");
      this.names.get(i).setTextColor(bags[i] == bag ? Style.BRASS_LIGHT
          : Session.profile.isUnlocked(bags[i]) ? Style.BONE : Style.MUTED);
    }
    // a newly chosen bag starts at its deepest open depth: that is where the next step is
    this.stake = Session.profile.deepestOpen(bag);
    this.showDepth();
  }

  private void changeDepth(int by) {
    int depth = this.stake.depth() + by;
    if (depth < 0 || depth > Session.profile.deepestOpen(this.bag).depth()) {
      Sfx.play(this, Sfx.DENY, 50);
      return;
    }
    this.stake = Stake.ofDepth(depth);
    Sfx.play(this, Sfx.PICK, 60);
    this.showDepth();
  }

  private void showDepth() {
    this.depthLabel.showText(this.stake.depth() == 0 ? I18n.t("stake.surface.title") : Names.stake(this.stake));
    this.depthDesc.showText(this.stake.depth() == 0 ? I18n.t("stake.surface.desc")
        : I18n.t("stake.adds", Names.stakeDesc(this.stake)));
    this.shallower.setEnabled(this.stake.depth() > 0);
    this.deeper.setEnabled(this.stake.depth() < Session.profile.deepestOpen(this.bag).depth());
  }

  private void start() {
    long code = this.seed.toString().isBlank() ? SeedCode.random() : SeedCode.parse(this.seed.toString());
    RunState run = RunState.start(this.bag, code, this.stake, Session.profile.locked());
    Session.run = run;
    Session.daily = null;
    Session.profile.runsStarted++;
    Session.profile.save();
    Session.achievements.runStarted();
    RunSave.save(run, RunSave.Phase.KEEPSAKE);
    this.go(() -> new KeepsakeStage(run));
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
      BagType b = bags[i];
      boolean open = Session.profile.isUnlocked(b);
      int won = Session.profile.deepestWon(b);
      String body = open ? I18n.t("bag." + b.id() + ".desc") + "\n\n" + I18n.t("bag." + b.id() + ".lore")
          + (won >= 0 ? "\n\n" + I18n.t("bags.won", won) : "")
          : lockText(b);
      this.tooltip.requestIn(cardX(i), ROW_Y[i / 4], CARD_W, CARD_H, I18n.t("bag." + b.id() + ".name"), body);
    }
    this.tooltip.requestIn(SEED_X, SEED_Y, SEED_WIDTH, 22, I18n.t("bags.seed"), I18n.t("bags.seed.tip"));
    this.tooltip.requestIn(0, DEPTH_Y + 4, 300, 22, I18n.t("stake.what"), I18n.t("stake.what.tip")
        + (this.stake.depth() > 0 ? "\n\n" + Names.stakeAll(this.stake) : ""));
  }

  private static String lockText(BagType bag) {
    int hall = Profile.unlockHall(bag);
    return hall > 0 ? I18n.t("bags.locked", hall) : Names.lockReason("bag:" + bag.id());
  }

  private void drawBag(BagType bag, double x, double y) {
    boolean unlocked = Session.profile.isUnlocked(bag);
    BagCard card = new BagCard(x, y, () -> this.select(bag));
    this.cards.add(card);
    this.add(card);
    for (int k = 0; k < 3; k++) {
      Sprite stone = new Sprite();
      int[][] faces = {{1, 3}, {5, 6}, {2, 4}};
      stone.addCostume("s", Assets.stone(bag.theme, faces[k][0], faces[k][1]));
      stone.setPosition(x + (k - 1) * 24, y + 24 + (k == 1 ? 4 : 0));
      stone.getShaders().add("stone", Assets.SHADER_STONE);
      stone.disableHitbox();
      if (!unlocked) {
        stone.setTransparency(70);
      }
      this.add(stone);
    }
    Label name = new Label(I18n.t("bag." + bag.id() + ".name"), x, y - 16, Style.TEXT, unlocked ? Style.BONE : Style.MUTED);
    this.names.add(name);
    this.add(name);
    int won = Session.profile.deepestWon(bag);
    String sub = !unlocked ? I18n.t("bags.locked.short") : won >= 0 ? I18n.t("bags.won.short", won)
        : I18n.t("bags.new");
    this.add(new Label(sub, x, y - 36, Style.TEXT, won >= 0 ? Style.SOULS : Style.MUTED).fitWidth(CARD_W - 16));
  }

  /** A bag card: a panel that selects its bag on a left click. */
  private static final class BagCard extends Panel {
    private final Runnable action;

    BagCard(double x, double y, Runnable action) {
      super("card", x, y, CARD_W, CARD_H);
      this.action = action;
      this.addCostume("card_hover", Assets.ui("card_hover"));
      this.switchCostume("card");
      this.clickable();
    }

    @Override
    public void whenClicked() {
      if (boneyard.game.ui.Input.isLeft()) {
        Sfx.play(this.getStage(), Sfx.CLICK, 60);
        this.action.run();
      }
    }
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE) {
      this.go(TitleStage::new);
    } else if (key == KeyCode.ENTER) {
      this.start();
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
