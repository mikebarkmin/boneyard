package boneyard.game.stages;

import boneyard.core.content.Boss;
import boneyard.core.content.HouseRule;
import boneyard.core.content.TableModifier;
import boneyard.core.content.ToolType;
import boneyard.core.content.bosses.BoneyardKing;
import boneyard.core.model.Cell;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Placement;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableReward;
import boneyard.core.run.TableState;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreResult;
import boneyard.core.scoring.ScoreStep;
import boneyard.core.scoring.ScoringEngine;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Music;
import boneyard.game.Names;
import boneyard.game.RunSave;
import boneyard.game.Session;
import boneyard.game.Sfx;
import boneyard.game.Style;
import boneyard.game.fx.SoulFire;
import boneyard.game.ui.IconSlot;
import boneyard.game.ui.Input;
import boneyard.game.ui.Label;
import boneyard.game.ui.Overlay;
import boneyard.game.ui.Panel;
import boneyard.game.ui.RarityLook;
import boneyard.game.ui.SoulCount;
import boneyard.game.ui.UiButton;
import boneyard.game.view.BoardStyle;
import boneyard.game.view.GridView;
import boneyard.game.view.PatternExampleView;
import boneyard.game.view.HandView;
import boneyard.game.view.StoneSprite;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.openpatch.scratch.Color;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.MouseCode;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.TextAlign;

/**
 * The table: the grid in the middle, the hand below, the score on the left and the house rules
 * and tools on the right.
 *
 * <p>All rules live in {@link TableState}. This stage only turns clicks into calls on the table
 * and shows what happened; after a play it animates the {@link ScoreResult}'s steps with
 * {@link ScoreAnimator}.
 */
public class TableStage extends BaseStage {

  // The stage is 640 x 360. Left column: numbers. Middle: grid, hand, buttons. Right column:
  // house rules, tools, the boneyard and the menu buttons.
  static final double GRID_X = 0;
  // the board at double size: 8 x 6 cells of 40 px (320 x 240), one status line above it
  static final double GRID_Y = 29;
  static final double CELL = 40;
  static final double HAND_X = GRID_X;
  static final double HAND_Y = -134;
  static final double LEFT_X = -254;
  static final double RIGHT_X = 254;
  static final double COLUMN_W = 124;
  private static final double COLUMN_Y = -12;
  private static final double COLUMN_H = 320;
  static final double SCORE_Y = -56;
  static final double BOSS_PORTRAIT_Y = 54;
  /** The play buttons sit in the right column, under the boneyard. */
  static final double BUTTON_X = RIGHT_X;
  static final double BUTTON_W = 104;
  static final double PILE_Y = -29;

  private final RunState run;
  private final TableState table;
  private final GridView grid;
  private final HandView hand;
  private final ScoreAnimator animator;

  // left column
  private final String tableName;
  private final String tableDesc;
  private final Label scoreLabel;
  private final Label pointsLabel;
  private final Label multLabel;
  private final Label playsLabel;
  private final Label knocksLabel;
  private final SoulCount soulsLabel;
  private final Label bossTwist;
  /** A boss's seals beside its portrait: lit while unbroken. */
  private final List<Sprite> sealPips = new ArrayList<>();
  /** "TRIBUTE", or on a boss table "TRIBUTE 1/2": which of its two lines is being scored. */
  private Label targetHeading;
  /** A boss table's two tributes beside the heading: hollow until paid. */
  private final List<Sprite> tributeMarks = new ArrayList<>();
  /** The boss's portrait in the left column; it changes to the raging one in the second half. */
  private IconSlot bossPortrait;
  /** The boss table's half shown so far, to notice when the first line is reached. */
  private int shownPhase;
  // middle
  private final Label status;
  private static final double CHIP_W = 54;
  private static final double CHIP_H = 20;
  /** The points and Mult chips, which punch (grow for a moment) when their number changes. */
  private final Panel pointsChip;
  private final Panel multChip;
  private int pointsPunch;
  private int multPunch;
  /** Flames around the chips when a play is big enough to beat the score line on its own. */
  private final SoulFire soulFire;
  /** The place of this table: ground, walls, scene and weather. */
  private final BoardStyle style;
  /** The status line shows a play hint or the patterns made by the staged stones. */
  private String hint = "";
  private String stagedPatterns = "";
  private String wakeHint = "";
  private Set<Pos> stagedWakeTargets = Set.of();
  private final UiButton playButton;
  private final UiButton knockButton;
  private final UiButton undoButton;
  private final UiButton sortButton;
  // right column
  private final List<IconSlot> ruleSlots = new ArrayList<>();
  private final List<IconSlot> toolSlots = new ArrayList<>();
  private final IconSlot relicSlot;
  private final Label pileLabel;

  private List<Placement> options = List.of();
  private Placement hoverPlacement;
  private int optionIndex;
  private long shownScore;
  private boolean finished;
  /** Whether no stone in the hand fits; computed after every change, not every tick. */
  private boolean blocked;

  public TableStage(RunState run, TableState table) {
    super();
    this.run = run;
    this.table = table;
    String theme = run.bagType().theme;
    Boss boss = table.boss();
    BoardStyle style = BoardStyle.of(boss);
    Music.playPlot(boss);
    if (boss != null && boss.isEnraged() && !boss.isBroken() && !table.isOver()) {
      if (table.phase() >= 3) {
        Music.playFinal(boss);
      } else {
        Music.playRage(boss);
      }
    }
    this.style = style;
    this.background.setStyle(style);
    TableModifier modifier = table.offer().modifier();
    this.tableName = boss != null ? Names.boss(boss)
        : modifier == TableModifier.PLAIN ? I18n.t("table.kind." + table.offer().kind().name())
            : Names.modifier(modifier);
    this.tableDesc = boss != null ? Names.bossDesc(boss) + "\n" + I18n.t("boss.fight", boss.lines())
        : modifier == TableModifier.PLAIN ? I18n.t("table.plain") : Names.modifierDesc(modifier);

    // ---- left column: where we are and the numbers ------------------------------------------
    double lx = LEFT_X;
    this.add(new Panel(lx, COLUMN_Y, COLUMN_W, COLUMN_H));
    String hall = run.isEndless() ? I18n.t("table.hall.endless", run.hall())
        : I18n.t("table.hall", run.hall(), RunState.HALLS);
    if (run.stake().depth() > 0) {
      hall = I18n.t("table.depth", hall, run.stake().depth());
    }
    this.add(new Label(hall, lx, 132, Style.TEXT, Style.BRASS_LIGHT).fitWidth(COLUMN_W - 12));
    this.add(new Label(this.tableName, lx, 112, Style.TEXT, boss != null ? Style.BAD : Style.BONE,
        TextAlign.CENTER, COLUMN_W - 20));
    if (boss != null) {
      IconSlot portrait = new IconSlot(this.tooltip, lx, BOSS_PORTRAIT_Y);
      portrait.setIcon(boss.isBroken() || table.phase() == 1 ? Assets.boss(boss.id())
          : table.phase() == 2 ? Assets.bossRage(boss.id()) : Assets.bossFinal(boss.id()));
      this.bossPortrait = portrait;
      this.add(portrait);
      // a pip for every seal the fight can lay, beside the portrait; the later ones show once laid
      int pips = boss.maxSeals();
      double step = pips <= 3 ? 16 : 48.0 / (pips - 1);
      for (int i = 0; i < pips; i++) {
        Sprite pip = new Sprite();
        pip.addCostume("seal", Assets.ui("seal"));
        pip.setPosition(lx + 46, BOSS_PORTRAIT_Y + (pips <= 3 ? 16 : 24) - i * step);
        pip.disableHitbox();
        this.sealPips.add(pip);
        this.add(pip);
      }
    } else {
      Sprite stone = new Sprite();
      stone.addCostume("s", Assets.stone(theme, 5, 6));
      stone.setPosition(lx, 68);
      stone.setDirection(0);
      stone.disableHitbox();
      this.add(stone);
    }
    // one line, as wide as the panel allows: "Gleich: 12 stürzen" must not wrap onto the score line
    this.bossTwist = new Label("", lx, 17, Style.TEXT, Style.BAD, TextAlign.CENTER, COLUMN_W - 8);
    this.add(this.bossTwist);
    // each label 20 px above its number (6 px clear under the label), the pairs 8 px apart
    this.targetHeading = new Label(I18n.t("table.target"), lx, 4, Style.TEXT, Style.MUTED);
    this.add(this.targetHeading);
    this.shownPhase = table.phase();
    if (boss != null) {
      for (int i = 0; i < boss.lines(); i++) {
        Sprite mark = new Sprite();
        mark.addCostume("open", Assets.ui("tribute_open"));
        mark.addCostume("paid", Assets.ui("tribute_paid"));
        mark.setPosition(lx, 4); // placed beside the heading in refreshBoss
        mark.disableHitbox();
        this.tributeMarks.add(mark);
        this.add(mark);
      }
    }
    this.add(new Label(Style.number(table.target()), lx, -16, Style.TEXT_BIG, Style.BRASS).fitWidth(COLUMN_W - 20));
    this.add(new Label(I18n.t("table.score"), lx, SCORE_Y + 20, Style.TEXT, Style.MUTED));
    this.scoreLabel = new Label("0", lx, SCORE_Y, Style.TEXT_BIG, Style.BONE).fitWidth(COLUMN_W - 20);
    this.add(this.scoreLabel);

    this.soulFire = new SoulFire(lx, -60);
    this.add(this.soulFire);
    this.pointsChip = new Panel("chip_points", lx - 31, -81, CHIP_W, CHIP_H);
    this.multChip = new Panel("chip_mult", lx + 31, -81, CHIP_W, CHIP_H);
    this.add(this.pointsChip);
    this.add(this.multChip);
    this.pointsLabel = new Label("0", lx - 31, -80, Style.TEXT, Style.BONE);
    this.multLabel = new Label("0", lx + 31, -80, Style.TEXT, Style.BONE);
    this.add(this.pointsLabel);
    this.add(this.multLabel);
    this.add(new Label("x", lx, -80, Style.TEXT, Style.BONE));

    // Keep room for the translated counter names and the numbers on the same row.
    this.add(new Label(I18n.t("table.plays"), lx - 51, -107, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0));
    this.add(new Label(I18n.t("table.knocks"), lx - 51, -128, Style.TEXT, Style.MUTED, TextAlign.LEFT, 0));
    this.playsLabel = new Label("", lx + 51, -107, Style.TEXT, Style.POINTS, TextAlign.RIGHT, 0);
    this.knocksLabel = new Label("", lx + 51, -128, Style.TEXT, Style.MULT, TextAlign.RIGHT, 0);
    this.add(this.playsLabel);
    this.add(this.knocksLabel);
    this.soulsLabel = new SoulCount(lx, -151, Style.TEXT_BIG).fitWidth(COLUMN_W - 20);
    this.add(this.soulsLabel);

    // ---- middle: grid, hand, buttons --------------------------------------------------------
    this.grid = new GridView(this, table, theme, style, GRID_X, GRID_Y, CELL);
    this.status = new Label("", GRID_X, 166, Style.TEXT, Style.BONE).withShadow();
    this.add(this.status);
    this.hand = new HandView(this, theme, HAND_X, HAND_Y, RIGHT_X, PILE_Y);
    this.hand.onClick(this::handClicked);
    this.playButton = new UiButton(I18n.t("button.play"), BUTTON_X, -61, BUTTON_W, 22, "button_green", this::play);
    this.knockButton = new UiButton(I18n.t("button.knock"), BUTTON_X, -84, BUTTON_W, 22, this::knock);
    this.undoButton = new UiButton(I18n.t("button.undo"), BUTTON_X, -107, BUTTON_W, 22, "button_blue", this::unstage);
    this.sortButton = new UiButton(I18n.t("button.sort"), BUTTON_X, -130, BUTTON_W, 22, "button_blue", this::sortHand);
    this.playButton.withTooltip(this.tooltip, I18n.t("button.play"), I18n.t("button.play.tip"));
    this.knockButton.withTooltip(this.tooltip, I18n.t("button.knock"), I18n.t("button.knock.tip"));

    // ---- right column: house rules, tools, the boneyard, menu --------------------------------
    double rx = RIGHT_X;
    this.add(new Panel(rx, COLUMN_Y, COLUMN_W, COLUMN_H));
    this.add(new Label(I18n.t("table.rules"), rx, 132, Style.TEXT, Style.BRASS_LIGHT));
    for (int i = 0; i < run.ruleSlots(); i++) {
      double sx = rx - 36 + (i % 3) * 36;
      IconSlot slot = new IconSlot(this.tooltip, sx, i < 3 ? 105 : 70);
      this.ruleSlots.add(slot);
      this.add(slot);
    }
    // the boss relic has its own slot, after the charms
    this.relicSlot = new IconSlot(this.tooltip, rx + 36, 70);
    this.add(this.relicSlot);
    this.add(new Label(I18n.t("table.tools"), rx, 43, Style.TEXT, Style.BRASS_LIGHT));
    for (int i = 0; i < RunState.TOOL_SLOTS; i++) {
      final int index = i;
      IconSlot slot = new IconSlot(this.tooltip, rx - 18 + i * 36, 17);
      slot.setAction(() -> {
        if (Input.isLeft()) {
          this.useTool(index);
        }
      });
      this.toolSlots.add(slot);
      this.add(slot);
    }
    this.add(new Label(I18n.t("table.boneyard"), rx, -9, Style.TEXT, Style.BRASS_LIGHT));
    Sprite pile = new Sprite();
    pile.addCostume("back", Assets.stoneBack(theme));
    // lying on its side (20 px tall, not 40): the column has no room for a standing stone between
    // the heading and the play buttons
    pile.setPosition(rx - 20, PILE_Y);
    pile.setDirection(0);
    pile.disableHitbox();
    this.add(pile);
    this.pileLabel = new Label("", rx + 24, PILE_Y, Style.TEXT, Style.BONE);
    this.add(this.pileLabel);
    // the patterns and the bag are in the menu now, so the column has room for the play buttons
    this.add(this.playButton);
    this.add(this.knockButton);
    this.add(this.undoButton);
    this.add(this.sortButton);
    this.add(new UiButton(I18n.t("button.menu"), rx, -153, BUTTON_W, 22, "button", this::showMenu)
        .withTooltip(this.tooltip, I18n.t("button.menu"), I18n.t("button.menu.tip")));

    this.animator = new ScoreAnimator(this, this.grid, this.fx);
    this.hand.sync(table.hand());
    this.refreshRules();
    this.refreshNumbers();
    this.updatePreview();
    this.setStatus(I18n.t(boss != null && table.playNumber() == 1 ? "boss.hint"
        : table.grid().isEmpty() ? "hint.first" : "hint.select"));
    this.refreshBoss();
    // the relic carried from a beaten boss lingers at the edges of the screen
    this.fx.relicAura(BoardStyle.ofRelic(run.relic()));
    if (boss != null && !table.isOver() && table.playNumber() == 1 && table.pending().isEmpty()) {
      this.intro = new BossIntro(this, this.fx, boss, style.tint(), run.hall(), table.target());
    }
  }

  static TableStage restore(RunSave save) {
    TableStage stage = new TableStage(save.run(), save.table());
    if (save.tutorial()) {
      stage.startTutorial();
    }
    if (save.reward() != null) {
      stage.finished = true;
      if (save.reward().won()) {
        stage.showCleared(save.reward());
      } else {
        stage.showLost();
      }
    } else if (save.table().isOver()) {
      stage.finished = true;
      stage.finish();
    }
    return stage;
  }

  private void saveTable() {
    RunSave.save(this.table, this.coach != null, null);
  }

  // ---- accessors for the animator --------------------------------------------------------

  TableState table() {
    return this.table;
  }

  IconSlot relicSlot() {
    return this.relicSlot;
  }

  IconSlot ruleSlot(int index) {
    return index < this.ruleSlots.size() ? this.ruleSlots.get(index) : null;
  }

  void showCalc(double points, double mult) {
    this.pointsLabel.showText(Style.chipPoints(Math.round(points)));
    this.multLabel.showText(Style.mult(mult));
  }

  /** The points (or the Mult) chip grows for a few frames: the number just changed. */
  void punchCalc(boolean points) {
    if (boneyard.game.Session.settings.reduceMotion) {
      return;
    }
    Panel chip = points ? this.pointsChip : this.multChip;
    chip.setWidth(CHIP_W + 6);
    chip.setHeight(CHIP_H + 4);
    if (points) {
      this.pointsPunch = 5;
    } else {
      this.multPunch = 5;
    }
  }

  private void relaxCalc() {
    if (this.pointsPunch > 0 && --this.pointsPunch == 0) {
      this.pointsChip.setWidth(CHIP_W);
      this.pointsChip.setHeight(CHIP_H);
    }
    if (this.multPunch > 0 && --this.multPunch == 0) {
      this.multChip.setWidth(CHIP_W);
      this.multChip.setHeight(CHIP_H);
    }
  }

  SoulFire soulFire() {
    return this.soulFire;
  }

  void showScore(long score) {
    this.shownScore = score;
    this.scoreLabel.showText(Style.number(score));
  }

  long shownScore() {
    return this.shownScore;
  }

  void playSound(String name, double volume) {
    Sfx.play(this, name, volume);
  }

  // ---- input -----------------------------------------------------------------------------

  private boolean busy() {
    return this.animator.isRunning() || this.isOverlayOpen() || this.finished
        || this.intro != null && this.intro.isRunning();
  }

  /** The boss's entrance, on a boss table before its first play; null otherwise. */
  private BossIntro intro;

  /** For the tour: the boss's entrance stays on screen. */
  void tourHoldIntro() {
    if (this.intro != null) {
      this.intro.holdForTour();
    }
  }

  private void handClicked(Stone stone, boolean right) {
    if (this.busy()) {
      return;
    }
    if (right) {
      if (this.hand.marked().contains(stone) || this.table.canKnock()) {
        this.hand.toggleMark(stone, TableState.MAX_KNOCK);
        Sfx.play(this, Sfx.PICK, 50);
      }
      return;
    }
    if (this.hand.selected() == stone) {
      // picked up again: a drag, or (released without moving) a click that puts it back
      this.startDrag(stone, true);
      return;
    }
    if (!this.table.canStage()) {
      Sfx.play(this, Sfx.DENY, 50);
      this.setStatus(I18n.t("hint.full", this.table.maxPerPlay()));
      return;
    }
    this.hand.select(stone);
    this.options = this.table.legalMoves(stone);
    this.optionIndex = 0;
    Sfx.play(this, Sfx.PICK, 70);
    // the glow shows where the stone matches; anywhere else next to an end it would break a joint
    Set<Pos> hot = this.options.stream().filter(p -> !p.join().isBroken()).map(Placement::first)
        .collect(Collectors.toCollection(LinkedHashSet::new));
    this.grid.setHot(this.table.grid().isEmpty() ? Set.of() : hot);
    this.setStatus(this.options.isEmpty() ? I18n.t("hint.nowhere")
        : hot.isEmpty() && !this.table.grid().isEmpty() ? I18n.t("hint.onlybroken") : I18n.t("hint.place"));
    this.startDrag(stone, false);
  }

  /** The debug tour keeps its ghost, wherever the pointer is. */
  private boolean tourGhost;

  /** The debug tour: show a stone held over a spot where it would break a joint. */
  /** For the tour: the window after a plot, won or lost, opened on the first frames. */
  int tourResult;

  void tourShowResult(boolean won) {
    this.tourResult = won ? 1 : 2;
  }

  private void openTourResult(boolean won) {
    if (won) {
      this.table.debugWin();
      this.showCleared(this.run.finishTable(this.table));
    } else {
      this.run.finishTable(this.table);
      this.showLost();
    }
  }

  void tourShowBrokenGhost() {
    this.tourGhost = true;
    for (Stone s : this.table.hand()) {
      for (Placement p : this.table.legalMoves(s)) {
        if (p.join().isBroken()) {
          this.handClicked(s, false);
          this.dragStone = null;
          this.grid.showGhost(p);
          this.setStatus(I18n.t("hint.broken"));
          return;
        }
      }
    }
  }

  // ---- drag and drop ---------------------------------------------------------------------

  /** The stone held by the pointer since the button went down, or null. */
  private Stone dragStone;
  /** Whether it has moved far enough to count as a drag (else it was a click). */
  private boolean dragging;
  private double pressX;
  private double pressY;
  /** It was already selected: released without a drag, it goes back. */
  private boolean deselectOnRelease;

  private void startDrag(Stone stone, boolean wasSelected) {
    this.dragStone = stone;
    this.dragging = false;
    this.deselectOnRelease = wasSelected;
    this.pressX = this.getMouseX();
    this.pressY = this.getMouseY();
  }

  /**
   * Every tick: the held stone follows the pointer, and is put down where it is released (on the
   * placement the ghost shows), or flies back into the hand. A press and release without moving is
   * a click, which keeps the old way: select a stone, then click a cell.
   */
  private void updateDrag() {
    if (this.dragStone == null) {
      return;
    }
    StoneSprite sprite = this.hand.spriteOf(this.dragStone);
    if (sprite == null || this.busy()) {
      this.dragStone = null;
      this.dragging = false;
      return;
    }
    if (this.isMouseDown()) {
      if (!this.dragging && Math.hypot(this.getMouseX() - this.pressX, this.getMouseY() - this.pressY) > 4) {
        this.dragging = true;
        this.deselectOnRelease = false;
        sprite.goToFrontLayer();
      }
      if (this.dragging) {
        sprite.jumpTo(Math.round(this.getMouseX()), Math.round(this.getMouseY()));
        // over a spot, the ghost shows where it lands; the stone itself fades back
        sprite.setTransparency(this.hoverPlacement != null ? 75 : 0);
      }
      return;
    }
    // released
    boolean dragged = this.dragging;
    boolean back = this.deselectOnRelease;
    this.dragStone = null;
    this.dragging = false;
    sprite.setTransparency(0);
    if (dragged) {
      if (this.hoverPlacement != null) {
        this.stagePlacement(this.hoverPlacement);
      } else {
        this.deselect();
        Sfx.play(this, Sfx.PICK, 40);
      }
    } else if (back) {
      this.deselect();
    }
  }

  private void deselect() {
    if (this.dragStone != null) {
      StoneSprite held = this.hand.spriteOf(this.dragStone);
      if (held != null) {
        held.setTransparency(0);
      }
    }
    this.dragStone = null;
    this.dragging = false;
    this.hand.select(null);
    this.options = List.of();
    this.hoverPlacement = null;
    this.showWakePreview(null);
    this.grid.setHot(Set.of());
    this.grid.hideGhost();
    this.renderStatus();
  }

  @Override
  public void whenMouseClicked(MouseCode button) {
    super.whenMouseClicked(button);
    if (this.intro != null && this.intro.isRunning()) {
      this.intro.skip();
      return;
    }
    // Hand stones draw above the grid. Let their sprite handle clicks where the two overlap.
    if (this.busy() || this.hand.hovered() != null) {
      return;
    }
    Pos pos = this.grid.posAt(this.getMouseX(), this.getMouseY());
    if (pos == null) {
      return;
    }
    if (button == MouseCode.RIGHT) {
      if (this.hand.selected() != null) {
        this.deselect();
      } else {
        this.unstage();
      }
    } else if (button == MouseCode.LEFT && this.hoverPlacement != null) {
      this.stagePlacement(this.hoverPlacement);
    } else if (button == MouseCode.LEFT && this.hand.selected() == null && !this.isOverlayOpen()) {
      this.table.pending().stream().filter(st -> st.first().equals(pos) || st.second().equals(pos))
          .findFirst().ifPresent(this::liftFromBoard);
    }
  }

  /**
   * A stone staged this play, picked up from the board: it hangs on the pointer as if taken from
   * the hand, to be dropped on another spot or anywhere else to go back into the hand. Stones that
   * hung on it come back into the hand too (see {@link TableState#pickUp}).
   */
  private void liftFromBoard(PlacedStone target) {
    List<PlacedStone> before = new ArrayList<>(this.table.pending());
    java.util.Map<Stone, StoneSprite> sprites = new java.util.IdentityHashMap<>();
    for (PlacedStone p : before.subList(before.indexOf(target), before.size())) {
      StoneSprite sprite = this.grid.release(p);
      if (sprite != null) {
        sprites.put(p.stone(), sprite);
      }
    }
    List<Stone> back = this.table.pickUp(target);
    this.saveTable();
    for (Stone st : back) {
      StoneSprite sprite = sprites.remove(st);
      if (sprite != null) {
        this.hand.adopt(sprite);
      }
    }
    for (PlacedStone p : this.table.pending()) {
      StoneSprite sprite = sprites.remove(p.stone());
      if (sprite != null) {
        this.grid.adopt(p, sprite);
      }
    }
    this.hand.sync(this.table.hand());
    this.grid.sync();
    this.updatePreview();
    // held at once, as if dragged out of the hand
    this.handClicked(target.stone(), false);
    StoneSprite held = this.hand.spriteOf(target.stone());
    if (this.dragStone == target.stone() && held != null) {
      this.dragging = true;
      this.deselectOnRelease = false;
      held.goToFrontLayer();
      held.jumpTo(Math.round(this.getMouseX()), Math.round(this.getMouseY()));
    }
  }

  @Override
  public void whenMouseWheelMoved(double steps) {
    // over a hand too big to show at once, the wheel scrolls it; elsewhere it turns the held stone
    if (this.hand.scrolls() && this.hand.isOver(this.getMouseX(), this.getMouseY()) && !this.isOverlayOpen()) {
      this.hand.scroll(steps > 0 ? 1 : -1);
      return;
    }
    this.optionIndex++;
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (this.finished) {
      return;
    }
    if (this.intro != null && this.intro.isRunning()) {
      this.intro.skip();
      return;
    }
    if (key == KeyCode.ESCAPE) {
      if (this.isOverlayOpen()) {
        this.closeOverlay();
      } else if (this.hand.selected() != null) {
        this.deselect();
      } else {
        this.showMenu();
      }
      return;
    }
    if (this.busy()) {
      return;
    }
    switch (key) {
      case ENTER, SPACE -> this.play();
      case K -> this.knock();
      case BACKSPACE, Z -> this.unstage();
      case S -> this.sortHand();
      case R -> this.optionIndex++;
      case TAB -> this.showPatterns();
      case B -> this.showBag();
      default -> {
        int digit = key.ordinal() - KeyCode.DIGIT_1.ordinal();
        if (digit >= 0 && digit < 9 && digit < this.hand.order().size()) {
          this.handClicked(this.hand.order().get(digit), false);
        }
      }
    }
    if (Session.debug) {
      this.debugKey(key);
    }
  }

  private void debugKey(KeyCode key) {
    if (key == KeyCode.F1) {
      this.run.addSouls(20);
      this.saveTable();
      this.refreshNumbers();
    } else if (key == KeyCode.F2 && !this.finished) {
      this.finished = true;
      this.finish();
    } else if (key == KeyCode.F3 && !this.finished) {
      // win this table at once: to reach the King and endless mode quickly
      this.table.debugWin();
      this.showScore(this.table.score());
      this.finished = true;
      this.finish();
    }
  }

  // ---- actions ---------------------------------------------------------------------------

  private void stagePlacement(Placement placement) {
    PlacedStone placed = this.table.stage(placement);
    this.saveTable();
    StoneSprite sprite = this.hand.release(placement.stone());
    if (sprite != null) {
      this.grid.adopt(placed, sprite);
    }
    this.deselect();
    this.grid.sync();
    Sfx.play(this, Sfx.CLACK, 90);
    this.fx.shake(3);
    this.updatePreview();
    this.setStatus(this.table.canStage() ? I18n.t("hint.more", this.table.maxPerPlay() - this.table.pending().size())
        : I18n.t("hint.play"));
  }

  private void unstage() {
    if (this.busy()) {
      return;
    }
    PlacedStone last = this.table.unstage();
    if (last == null) {
      return;
    }
    this.saveTable();
    StoneSprite sprite = this.grid.release(last);
    if (sprite != null) {
      this.hand.adopt(sprite);
    }
    this.deselect();
    this.hand.sync(this.table.hand());
    this.grid.sync();
    Sfx.play(this, Sfx.PICK, 60);
    this.updatePreview();
  }

  private void sortHand() {
    if (this.busy()) {
      return;
    }
    this.table.sortHand();
    this.saveTable();
    this.hand.sync(this.table.hand());
    Sfx.play(this, Sfx.SHUFFLE, 60);
  }

  private void play() {
    if (this.busy()) {
      return;
    }
    if (this.table.pending().isEmpty()) {
      if (this.table.isBlocked() && !this.table.canKnock()) {
        this.table.pass();
        this.saveTable();
        Sfx.play(this, Sfx.KNOCK, 80);
        this.setStatus(I18n.t("hint.passed"));
        this.afterPlay();
      } else {
        Sfx.play(this, Sfx.DENY, 50);
        this.setStatus(I18n.t(this.table.isBlocked() ? "hint.blocked" : "hint.select"));
      }
      return;
    }
    this.deselect();
    this.hand.clearMarks();
    ScoreResult result = this.table.play();
    Session.achievements.afterPlay(this.table, result);
    if (result.total() > Session.profile.bestPlay) {
      Session.profile.bestPlay = result.total();
      Session.profile.save();
    }
    this.saveTable();
    this.stagedWakeTargets = Set.of();
    this.grid.showWakeTargets(this.stagedWakeTargets, null);
    this.stagedPatterns = "";
    this.renderStatus();
    this.setStatus("");
    this.animator.start(result, this.shownScore, this::afterPlay);
  }

  private void afterPlay() {
    this.grid.sync();
    this.hand.sync(this.table.hand());
    this.refreshNumbers();
    this.showCalc(0, 0);
    String bossNews = this.bossFeedback();
    if (this.table.isOver()) {
      this.finished = true;
      this.finish();
      return;
    }
    if (this.table.isBlocked()) {
      this.setStatus(I18n.t(this.table.canKnock() ? "hint.blocked" : "hint.mustpass"));
    } else {
      this.setStatus(bossNews != null ? bossNews : I18n.t("hint.select"));
    }
  }

  // ---- the boss fight --------------------------------------------------------------------

  /**
   * Shows what the boss did in the last play: broken seals burst, changed cells pulse, the rage
   * shakes the screen and speeds up the music.
   *
   * @return the news for the status line, or null
   */
  private String bossFeedback() {
    Boss boss = this.table.boss();
    this.refreshBoss();
    if (boss == null) {
      return null;
    }
    Boss.Turn turn = boss.lastTurn();
    String name = Names.boss(boss);
    String news = null;
    if (!turn.changed().isEmpty()) {
      for (Pos p : turn.changed()) {
        this.grid.cellAt(p).pulse();
        this.fx.sparks(this.grid.cellX(p.x()), this.grid.cellY(p.y()), Style.BAD, 6);
      }
      Sfx.play(this, moveSound(boss), 80);
      news = I18n.t("boss." + boss.id() + ".moved", turn.changed().size());
    }
    if (turn.skipped()) {
      news = I18n.t("boss.skipped", name);
    }
    for (Pos p : turn.brokenSeals()) {
      this.fx.sparks(this.grid.cellX(p.x()), this.grid.cellY(p.y()), Style.BRASS_LIGHT, 24);
      this.fx.sparks(this.grid.cellX(p.x()), this.grid.cellY(p.y()), Style.SOULS, 12);
    }
    if (!turn.brokenSeals().isEmpty()) {
      Sfx.play(this, Sfx.COIN, 80);
    }
    if (!turn.brokenSeals().isEmpty() && !turn.beaten()) {
      Sfx.play(this, Sfx.GLASS, 100);
      news = I18n.t(turn.souls() == 1 ? "boss.seal.broken.one" : "boss.seal.broken", name, boss.sealsBroken(), boss.sealsLaid(), turn.souls());
    }
    if (this.table.phase() > this.shownPhase) {
      // the first line is reached: the score crumbles back to nothing and the boss rages
      this.shownPhase = this.table.phase();
      this.fx.shake(10);
      this.fx.flash(0.35);
      this.fx.sparks(LEFT_X, SCORE_Y, Style.BAD, 30);
      Sfx.play(this, Sfx.CRUMBLE, 100);
      boolean last = this.shownPhase >= 3;
      if (!boss.isBroken()) {
        if (last) {
          Music.playFinal(boss);
          this.bossPortrait.setIcon(Assets.bossFinal(boss.id()));
          this.fx.flash(0.5);
          this.fx.sparks(LEFT_X, BOSS_PORTRAIT_Y, Style.SOULS, 50);
        } else {
          Music.playRage(boss);
          this.bossPortrait.setIcon(Assets.bossRage(boss.id()));
        }
        this.fx.sparks(LEFT_X, BOSS_PORTRAIT_Y, Style.BAD, 30);
      }
      news = I18n.t(last ? "boss.phase3" : "boss.phase2", name);
    }
    if (turn.beaten()) {
      this.fx.shake(10);
      this.fx.flash(0.5);
      Sfx.play(this, Sfx.BELL, 100);
      Music.playPlot(boss);
      if (turn.relicUp()) {
        this.refreshRules();
        this.fx.sparks(this.relicSlot.getX(), this.relicSlot.getY(), Style.BRASS_LIGHT, 40);
        news = I18n.t("boss.beaten.relic", name, Names.rule(this.run.relic()), Names.tier(this.run.relic().tier()));
      } else {
        news = I18n.t("boss.beaten.souls", name, turn.souls());
      }
    }
    boss.clearTurn();
    return news;
  }

  private static String moveSound(Boss boss) {
    return switch (boss.id()) {
      case "mason", "collapse", "mirror" -> Sfx.WALL;
      case "frost" -> Sfx.GLASS;
      case "accountant", "gambler" -> Sfx.COIN;
      case "hoarder" -> Sfx.CRUMBLE;
      case "king" -> Sfx.SHUFFLE;
      default -> Sfx.PAGE;
    };
  }

  /** The seal pips beside the portrait and the line under it: the boss's next move. */
  private void refreshBoss() {
    Boss boss = this.table.boss();
    if (boss == null) {
      return;
    }
    for (int i = 0; i < this.sealPips.size(); i++) {
      Sprite pip = this.sealPips.get(i);
      if (i < boss.sealsLaid()) {
        pip.show();
        // unbroken seals first, then the broken ones, faded
        pip.setTransparency(i < boss.seals().size() ? 0 : 80);
      } else {
        pip.hide();
      }
    }
    String heading = I18n.t("table.target.boss", this.table.phase(), boss.lines());
    this.targetHeading.showText(heading);
    // the diamonds beside the heading, read left to right: the left side takes the extra one
    double half = boneyard.game.ui.TextWrap.width(heading) / 2 + 7;
    int left = (this.tributeMarks.size() + 1) / 2;
    for (int i = 0; i < this.tributeMarks.size(); i++) {
      boolean paid = i + 1 < this.table.phase() || this.table.isWon();
      Sprite mark = this.tributeMarks.get(i);
      mark.switchCostume(paid ? "paid" : "open");
      double x = i < left ? -half - 10 * (left - 1 - i) : half + 10 * (i - left);
      mark.setPosition(LEFT_X + Math.round(x), 4);
    }
    String line;
    if (boss.isBroken()) {
      line = I18n.t("boss.status.beaten");
    } else if (boss instanceof BoneyardKing king) {
      List<boneyard.core.scoring.Pattern> off = king.twists();
      line = off.size() == 1 ? I18n.t("boss.king.next", Names.pattern(off.get(0)))
          : I18n.t("boss.king.next2", Names.pattern(off.get(0)), Names.pattern(off.get(1)));
    } else if (boss.isStunned()) {
      line = I18n.t("boss.status.stunned");
    } else if (!boss.moves()) {
      line = "";
    } else {
      line = I18n.t("boss." + boss.id() + ".next", boss.threat().size());
    }
    this.bossTwist.setTextColor(boss.isBroken() ? Style.GOOD : Style.BAD);
    this.bossTwist.showText(this.table.isOver() ? "" : line);
  }

  private void knock() {
    if (this.busy()) {
      return;
    }
    if (!this.table.canKnock() || this.hand.marked().isEmpty()) {
      Sfx.play(this, Sfx.DENY, 50);
      this.setStatus(I18n.t(this.table.knocksLeft() == 0 ? "hint.noknocks" : "hint.mark"));
      return;
    }
    this.deselect();
    List<Stone> knocked = new ArrayList<>(this.hand.marked());
    this.table.knock(knocked);
    this.saveTable();
    this.hand.clearMarks();
    this.hand.sync(this.table.hand());
    Sfx.play(this, Sfx.KNOCK, 90);
    this.fx.shake(5);
    this.refreshNumbers();
    this.updatePreview();
    this.setStatus(I18n.t("hint.knocked", knocked.size()));
  }

  private void useTool(int index) {
    if (this.busy() || index >= this.run.tools().size()) {
      return;
    }
    ToolType tool = this.run.tools().get(index);
    Stone target = this.hand.selected();
    if (tool.needsStone && target == null) {
      Sfx.play(this, Sfx.DENY, 50);
      this.setStatus(I18n.t("hint.toolstone", Names.tool(tool)));
      return;
    }
    if (!this.table.useTool(tool, target)) {
      Sfx.play(this, Sfx.DENY, 50);
      return;
    }
    this.saveTable();
    Sfx.play(this, tool == ToolType.SAW ? Sfx.WALL : Sfx.BUY, 90);
    this.fx.sparks(this.toolSlots.get(index).getX(), this.toolSlots.get(index).getY(), Style.BRASS_LIGHT, 24);
    this.deselect();
    for (Stone s : this.table.hand()) {
      StoneSprite sprite = this.hand.spriteOf(s);
      if (sprite != null) {
        sprite.refreshCostume();
        sprite.glow();
      }
    }
    this.hand.sync(this.table.hand());
    this.grid.sync();
    this.refreshRules();
    this.refreshNumbers();
    this.updatePreview();
    this.setStatus(I18n.t("hint.toolused", Names.tool(tool)));
  }

  // ---- end of the table ------------------------------------------------------------------

  private void finish() {
    TableReward reward = this.run.finishTable(this.table);
    RunSave.save(this.table, this.coach != null, reward);
    Session.achievements.afterTable(this.run, this.table);
    Session.profile.bestHall = Math.max(Session.profile.bestHall, this.run.hall());
    Session.profile.save();
    if (reward.won()) {
      this.fx.flash(0.6);
      this.fx.sparks(GRID_X, GRID_Y, Style.BRASS_LIGHT, 60);
      Sfx.play(this, Sfx.CROSSED, 70);
      this.showCleared(reward);
    } else {
      Sfx.play(this, Sfx.DENY, 100);
      this.showLost();
    }
  }

  private void showCleared(TableReward reward) {
    Overlay o = this.openOverlay(464, 224);
    o.title(I18n.t("cleared.title"), 86, Style.BRASS_LIGHT);
    o.label(I18n.t("cleared.score", Style.number(this.table.score()), Style.number(this.table.target())), 0, 55,
        Style.TEXT, Style.BONE);
    o.label(I18n.t("cleared.reward", reward.base()), 0, 31, Style.TEXT, Style.SOULS);
    o.label(I18n.t("cleared.plays", reward.unusedPlays()), 0, 10, Style.TEXT, Style.SOULS);
    o.label(I18n.t("cleared.total", reward.total()), 0, -19, Style.TEXT_BIG, Style.SOULS);
    if (reward.destroyedStones() > 0) {
      o.label(I18n.t("cleared.destroyed", reward.destroyedStones()), 0, -53, Style.TEXT, Style.BAD);
    }
    boolean lastBoss = this.table.offer().kind() == TableKind.BOSS && this.run.hall() == RunState.HALLS
        && !this.run.isEndless();
    o.button(I18n.t("button.continue"), 0, -84, 132, () -> {
      if (lastBoss) {
        this.run.advance();
        Session.achievements.runWon(this.run);
        Session.profile.runsWon++;
        Session.profile.save();
        this.go(() -> new GameOverStage(this.run, true));
      } else if (!this.run.relicChoices().isEmpty()) {
        // the boss left something behind
        RunSave.save(this.run, RunSave.Phase.RELIC);
        this.go(() -> new RelicStage(this.run));
      } else {
        this.go(ShopStage.enter(this.run));
      }
    });
  }

  private void showLost() {
    Overlay o = this.openOverlay(464, 224);
    o.title(I18n.t("lost.title"), 86, Style.BAD);
    o.label(I18n.t("cleared.score", Style.number(this.table.score()), Style.number(this.table.target())), 0, 55,
        Style.TEXT, Style.BONE);
    o.paragraph(I18n.t("lost.text"), 0, 25, 420);
    o.button(I18n.t("button.continue"), 0, -84, 132, () -> this.go(() -> new GameOverStage(this.table)));
  }

  // ---- overlays --------------------------------------------------------------------------

  void showPatterns() {
    if (this.isOverlayOpen()) {
      this.closeOverlay();
      return;
    }
    // the list on the left, an example board of the pattern under the pointer on the right
    Overlay o = this.openOverlay(624, 324);
    o.title(I18n.t("patterns.title"), 136, Style.BRASS_LIGHT);
    this.patternNames.clear();
    double y = PATTERN_TOP;
    for (Pattern p : Pattern.values()) {
      this.patternNames.add(o.add(new Label(Names.pattern(p), -290, y, Style.TEXT, Style.BONE, TextAlign.LEFT, 0)));
      o.add(new Label(Names.patternValue(p, this.run.levels()), -20, y, Style.TEXT, Style.BRASS, TextAlign.RIGHT, 0));
      y -= PATTERN_ROW;
    }
    o.button(I18n.t("button.close"), -156, -133, 100, this::closeOverlay);
    o.onClose(() -> {
      if (this.patternExample != null) {
        this.patternExample.remove();
        this.patternExample = null;
      }
      this.patternOverlay = null;
    });
    this.patternOverlay = o;
    this.patternShown = -1;
    this.showPatternExample(0);
  }

  private static final double PATTERN_TOP = 96;
  private static final double PATTERN_ROW = 22;
  private final List<Label> patternNames = new ArrayList<>();
  private Overlay patternOverlay;
  private PatternExampleView patternExample;
  private int patternShown = -1;

  private void showPatternExample(int index) {
    if (index == this.patternShown || this.patternOverlay == null) {
      return;
    }
    this.patternShown = index;
    if (this.patternExample != null) {
      this.patternExample.remove();
    }
    for (int i = 0; i < this.patternNames.size(); i++) {
      this.patternNames.get(i).setTextColor(i == index ? Style.BRASS_LIGHT : Style.BONE);
    }
    this.patternExample = new PatternExampleView(this.patternOverlay, Pattern.values()[index],
        this.run.bagType().theme, 152, 0, 284);
  }

  /** For the tour: the example of one pattern, wherever the pointer is. */
  void tourShowPattern(int index) {
    this.showPatternExample(index);
    this.patternTourLock = true;
  }

  private boolean patternTourLock;

  /** While the patterns window is open: the row under the pointer shows its example. */
  private void hoverPatterns() {
    if (this.patternOverlay == null || !this.isOverlayOpen() || this.patternTourLock) {
      return;
    }
    double mx = this.getMouseX();
    double my = this.getMouseY();
    int index = (int) Math.round((PATTERN_TOP - my) / PATTERN_ROW);
    if (mx > -300 && mx < -8 && index >= 0 && index < Pattern.values().length) {
      this.showPatternExample(index);
    }
  }

  private void showBag() {
    if (this.isOverlayOpen()) {
      this.closeOverlay();
      return;
    }
    BagOverlay.show(this, this.openOverlay(BagOverlay.WIDTH, BagOverlay.HEIGHT), this.run, this.table, null, this::closeOverlay);
  }

  void showMenu() {
    if (this.finished || this.animator.isRunning()) {
      return;
    }
    if (this.isOverlayOpen()) {
      this.closeOverlay();
      return;
    }
    Overlay o = this.openOverlay(224, 248);
    o.title(I18n.t("menu.title"), 96, Style.BRASS_LIGHT);
    o.button(I18n.t("button.resume"), 0, 56, 150, this::closeOverlay);
    o.button(I18n.t("button.patterns") + "  (Tab)", 0, 30, 150, () -> {
      this.closeOverlay();
      this.showPatterns();
    });
    o.button(I18n.t("button.bag") + "  (B)", 0, 4, 150, () -> {
      this.closeOverlay();
      this.showBag();
    });
    o.button(I18n.t("button.settings"), 0, -22, 150, () -> this.go(() -> new SettingsStage(() -> {
      TableStage stage = new TableStage(this.run, this.table);
      if (this.coach != null) {
        stage.startTutorial();
      }
      return stage;
    })));
    o.button(I18n.t("button.abandon"), 0, -48, 150, () -> {
      TableReward reward = this.run.finishTable(this.table);
      RunSave.save(this.table, this.coach != null, reward);
      this.go(() -> new GameOverStage(this.table));
    });
    String code = boneyard.core.run.SeedCode.format(this.run.seed());
    o.label(I18n.t("menu.seed", code), 0, -76, Style.TEXT, Style.MUTED);
    o.button(I18n.t("seed.copy"), 0, -98, 164, () -> boneyard.game.Clipboard.copy(code));
  }

  // ---- refreshing the view ---------------------------------------------------------------

  void setStatus(String text) {
    this.hint = text;
    this.renderStatus();
  }

  /**
   * Shows placement hints while a stone is held and the current patterns after it is placed.
   */
  private void renderStatus() {
    boolean showPatterns = !this.stagedPatterns.isEmpty() && this.hand.selected() == null;
    boolean showWake = !this.wakeHint.isEmpty();
    this.status.setTextColor(showWake ? Style.SOULS : showPatterns ? Style.BRASS_LIGHT : Style.BONE);
    this.status.showText(showWake ? this.wakeHint : showPatterns ? this.stagedPatterns : this.hint);
  }

  private void refreshNumbers() {
    this.blocked = this.table.isBlocked();
    this.playsLabel.showText(Integer.toString(this.table.playsLeft()));
    this.knocksLabel.showText(Integer.toString(this.table.knocksLeft()));
    this.soulsLabel.setValue(this.run.souls());
    this.pileLabel.showText(I18n.t("table.pile", this.table.drawPile().size(), this.run.bag().size()));
    if (!this.animator.isRunning()) {
      this.showScore(this.table.score());
    }
  }

  private void refreshRules() {
    HouseRule relic = this.run.relic();
    this.relicSlot.setIcon(relic == null ? null : Assets.rule(relic.id()));
    this.relicSlot.setTier(relic == null ? 0 : relic.tier());
    this.relicSlot.setRarity(relic == null ? null : relic.rarity());
    this.relicSlot.setInfo(relic == null ? I18n.t("relic.slot") : I18n.t("relic.kind") + ": " + Names.rule(relic),
        relic == null ? I18n.t("relic.slot.tip") : Names.ruleDesc(relic));
    this.relicSlot.setTransparency(relic == null ? 60 : 0);
    List<HouseRule> rules = this.run.rules();
    for (int i = 0; i < this.ruleSlots.size(); i++) {
      IconSlot slot = this.ruleSlots.get(i);
      if (i < rules.size()) {
        HouseRule r = rules.get(i);
        slot.setIcon(Assets.rule(r.id()));
        slot.setRarity(r.rarity());
        slot.setTier(r.tier());
        slot.setInfo(Names.rule(r), I18n.t("rarity." + r.rarity().name()) + "\n" + Names.ruleDesc(r),
            RarityLook.color(r.rarity()));
      } else {
        slot.setIcon(null);
        slot.setRarity(null);
        slot.setTier(0);
        slot.setInfo(null, null);
      }
    }
    List<ToolType> tools = this.run.tools();
    for (int i = 0; i < this.toolSlots.size(); i++) {
      IconSlot slot = this.toolSlots.get(i);
      if (i < tools.size()) {
        ToolType t = tools.get(i);
        slot.setIcon(Assets.tool(t.id()));
        slot.setInfo(Names.tool(t), Names.toolDesc(t) + "\n" + I18n.t(t.needsStone ? "tool.use.stone" : "tool.use"));
      } else {
        slot.setIcon(null);
        slot.setInfo(null, null);
      }
    }
  }

  private void updatePreview() {
    if (this.table.pending().isEmpty()) {
      this.stagedWakeTargets = Set.of();
      this.showWakePreview(null);
      this.stagedPatterns = "";
      this.renderStatus();
      this.showCalc(0, 0);
      return;
    }
    ScoreResult result = this.table.preview();
    List<ScoreStep> wakes = result.steps().stream().filter(step -> step.source().equals(ScoringEngine.WAKE)).toList();
    this.stagedWakeTargets = wakes.stream().map(ScoreStep::at).collect(Collectors.toSet());
    List<String> summary = new ArrayList<>(result.triggered().stream().map(Names::pattern).toList());
    if (!wakes.isEmpty()) {
      summary.add(I18n.t("hint.wake", Style.number(Math.round(wakes.stream().mapToDouble(ScoreStep::points).sum()))));
    }
    this.stagedPatterns = String.join(" · ", summary);
    this.showWakePreview(this.hoverPlacement);
    this.renderStatus();
    this.showCalc(result.points(), result.mult());
  }

  // ---- every tick ------------------------------------------------------------------------

  /** The debug tour: play the staged stones by itself after this many ticks (0: never). */
  int tourPlayAfter;
  private int tourTicks;

  // ---- the tutorial ------------------------------------------------------------------------

  /** Ossa's voice in the tutorial plot, or null in any other plot. */
  private boneyard.game.ui.Coach coach;

  /** Turns this plot into the guided tutorial plot (see {@link boneyard.core.run.Tutorial}). */
  public void startTutorial() {
    this.coach = new boneyard.game.ui.Coach(this, GRID_X, 172, 374);
    this.coachTick();
  }

  /** Every tick: what Ossa says follows what is on the board. */
  private void coachTick() {
    if (this.coach == null) {
      return;
    }
    // the plays made so far: the stone from "before" lies there as play 0
    int made = (int) this.table.grid().placed().stream().filter(p -> !this.table.pending().contains(p))
        .mapToInt(PlacedStone::play).filter(n -> n > 0).distinct().count();
    if (this.table.isOver()) {
      this.coach.say(I18n.t(this.table.isWon() ? "tut.won" : "tut.lost"));
      return;
    }
    if (made >= 2) {
      this.coach.say(I18n.t("tut.3"));
      return;
    }
    String lesson = "tut." + (made + 1);
    if (this.table.pending().isEmpty() || this.busy()) {
      this.coach.say(I18n.t(lesson));
      return;
    }
    Set<Pattern> found = this.table.preview().triggered();
    Pattern wanted = made == 0 ? Pattern.FIVES : Pattern.CHAIN;
    if (found.contains(wanted)) {
      this.coach.say(I18n.t(lesson + ".hit", Names.pattern(wanted)));
    } else if (!found.isEmpty()) {
      this.coach.say(I18n.t("tut.other", found.stream().map(Names::pattern).collect(Collectors.joining(", "))));
    } else {
      this.coach.say(I18n.t(lesson + ".miss"));
    }
  }

  @Override
  protected void tick() {
    this.coachTick();
    if (this.tourResult > 0 && ++this.tourTicks == 10) {
      this.openTourResult(this.tourResult == 1);
    }
    if (this.tourPlayAfter > 0 && ++this.tourTicks == this.tourPlayAfter) {
      this.play();
    }
    this.hoverPatterns();
    if (this.intro != null) {
      this.intro.update();
    }
    this.animator.update();
    this.relaxCalc();
    this.hand.layout();
    this.hand.hover();
    this.updateDrag();
    boolean busy = this.busy();
    boolean blockedPass = this.table.pending().isEmpty() && this.blocked;
    this.playButton.setText(this.table.pending().isEmpty() && blockedPass ? I18n.t("button.pass")
        : I18n.t("button.play"));
    this.playButton.setEnabled(!busy && (!this.table.pending().isEmpty() || blockedPass && !this.table.canKnock()));
    this.knockButton.setEnabled(!busy && this.table.canKnock() && !this.hand.marked().isEmpty());
    this.knockButton.setText(this.hand.marked().isEmpty() ? I18n.t("button.knock")
        : I18n.t("button.knock.n", this.hand.marked().size()));
    this.undoButton.setEnabled(!busy && !this.table.pending().isEmpty());
    this.sortButton.setEnabled(!busy);
    if (busy) {
      return;
    }
    // tooltips for the table, the boneyard, the hand and the grid
    this.tooltip.requestIn(LEFT_X, 92, COLUMN_W, 82, this.tableName, this.tableDesc);
    this.tooltip.requestIn(RIGHT_X, PILE_Y, COLUMN_W, 44, I18n.t("table.boneyard"), I18n.t("table.boneyard.tip"));
    Stone hovered = this.dragging ? null : this.hand.hovered();
    if (hovered != null) {
      this.tooltip.request(Names.stoneTitle(hovered), Names.stoneBody(hovered) + "\n" + I18n.t("hint.stonetip"));
    }
    Pos pos = this.grid.posAt(this.getMouseX(), this.getMouseY());
    if (!this.tourGhost) {
      this.updateGhost(pos);
    }
    if (pos != null && this.hand.selected() == null) {
      Cell cell = this.table.grid().cell(pos);
      if (cell.isFogged()) {
        this.tooltip.request(I18n.t("cell.fog.name"), I18n.t("cell.fog.desc"));
      } else if (cell.type() != boneyard.core.model.CellType.NORMAL || cell.restriction() != null
          && cell.restriction() != boneyard.core.model.Restriction.NONE) {
        String body = cell.type() == boneyard.core.model.CellType.NORMAL ? "" : Names.cellDesc(cell.type());
        if (cell.restriction() != boneyard.core.model.Restriction.NONE) {
          body = (body.isEmpty() ? "" : body + "\n") + Names.restriction(cell.restriction());
        }
        String title = cell.type() == boneyard.core.model.CellType.NORMAL ? I18n.t("restrict.title")
            : cell.type() == boneyard.core.model.CellType.WALL && I18n.has(this.style.wallKey())
                ? I18n.t(this.style.wallKey()) : Names.cell(cell.type());
        this.tooltip.request(title, body);
      }
      Boss boss = this.table.boss();
      if (boss != null && !boss.isBroken() && cell.isFree()) {
        if (boss.seals().contains(pos)) {
          this.tooltip.request(I18n.t("boss.seal.name"), I18n.t("boss.seal.desc"));
        } else if (boss.threat().contains(pos) && !boss.isStunned()) {
          this.tooltip.request(Names.boss(boss), I18n.t("boss." + boss.id() + ".move"));
        }
      }
    }
  }

  private void showWakePreview(Placement placement) {
    ScoringEngine.WakePreview wake = placement == null ? null : ScoringEngine.previewWake(this.table, placement);
    this.wakeHint = wake == null ? "" : I18n.t("hint.wake", Style.number(wake.points()));
    this.grid.showWakeTargets(this.stagedWakeTargets, wake == null ? null : wake.target());
    this.renderStatus();
  }

  private void clearGhost() {
    if (this.hoverPlacement != null) {
      this.hoverPlacement = null;
      this.showWakePreview(null);
    }
    this.grid.hideGhost();
  }

  /** Finds the placement under the pointer: the cell picks the first half, the pointer's side the second. */
  private void updateGhost(Pos pos) {
    if (this.hand.selected() == null || pos == null) {
      this.clearGhost();
      return;
    }
    List<Placement> here = new ArrayList<>();
    for (Placement p : this.options) {
      if (p.first().equals(pos)) {
        here.add(p);
      }
    }
    if (here.isEmpty()) {
      this.clearGhost();
      return;
    }
    double dx = this.getMouseX() - this.grid.cellX(pos.x());
    double dy = this.getMouseY() - this.grid.cellY(pos.y());
    double best = -Double.MAX_VALUE;
    Pos bestSecond = null;
    for (Placement p : here) {
      double sx = p.second().x() - p.first().x();
      double sy = -(p.second().y() - p.first().y());
      double score = sx * dx + sy * dy;
      if (score > best) {
        best = score;
        bestSecond = p.second();
      }
    }
    List<Placement> choices = new ArrayList<>();
    for (Placement p : here) {
      if (p.second().equals(bestSecond)) {
        choices.add(p);
      }
    }
    // a matching way first: a broken joint only when nothing else fits here (or the player turns to it)
    choices.sort(java.util.Comparator.comparing((Placement p) -> p.join().isBroken()));
    Placement chosen = choices.get(Math.floorMod(this.optionIndex, choices.size()));
    if (chosen != this.hoverPlacement) {
      this.hoverPlacement = chosen;
      this.grid.showGhost(chosen);
      this.showWakePreview(chosen);
    }
    if (chosen.join().isBroken()) {
      this.setStatus(I18n.t("hint.broken"));
    } else if (choices.stream().filter(p -> !p.join().isBroken()).count() > 1) {
      this.setStatus(I18n.t("hint.rotate"));
    }
  }
}
