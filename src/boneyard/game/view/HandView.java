package boneyard.game.view;

import boneyard.core.model.Stone;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import org.openpatch.scratch.Layer;
import org.openpatch.scratch.Stage;

/**
 * The player's hand: a row of stones at the bottom. A left click selects a stone for placing, a
 * right click marks it for a knock. The view only shows; the table stage decides what clicks do.
 */
public final class HandView {

  /** Stones in the hand are as big as on the board: double size. */
  public static final int SCALE = 2;
  private static final double SPACING = 46;
  /**
   * The centres of the stones never spread wider than this (the room between the left panel and
   * the buttons): more stones move closer together, down to {@link #MIN_SPACING}; past that the
   * hand scrolls, {@link #SCROLL_VISIBLE} stones at a time between two arrows.
   */
  private static final double MAX_WIDTH = 342;
  private static final double MIN_SPACING = 37;
  private static final int SCROLL_VISIBLE = 9;
  private static final double ARROW_ROOM = 20;
  private static final double LIFT = 8;
  private static final double SINK = 5;
  private static final double HOVER = 3;

  private final Stage stage;
  private final String theme;
  private final double cx;
  private final double cy;
  private final double spawnX;
  private final double spawnY;
  private final Map<Stone, StoneSprite> sprites = new IdentityHashMap<>();
  private final List<Stone> order = new ArrayList<>();
  private final Set<Stone> marked = new LinkedHashSet<>();
  private Stone selected;
  /** The first stone shown while the hand scrolls. */
  private int first;
  private final boneyard.game.ui.UiButton left;
  private final boneyard.game.ui.UiButton right;
  private BiConsumer<Stone, Boolean> onClick = (s, right) -> { };

  /**
   * @param spawnX where new stones come from (the boneyard)
   */
  public HandView(Stage stage, String theme, double cx, double cy, double spawnX, double spawnY) {
    this.stage = stage;
    this.theme = theme;
    this.cx = cx;
    this.cy = cy;
    this.spawnX = spawnX;
    this.spawnY = spawnY;
    double edge = MAX_WIDTH / 2 + 20 - ARROW_ROOM / 2 + 2;
    this.left = new boneyard.game.ui.UiButton("<", cx - edge, cy, 14, 40, "button_blue", () -> this.scroll(-1));
    this.right = new boneyard.game.ui.UiButton(">", cx + edge, cy, 14, 40, "button_blue", () -> this.scroll(1));
    for (boneyard.game.ui.UiButton b : new boneyard.game.ui.UiButton[] {this.left, this.right}) {
      stage.add(b);
      b.hide();
    }
  }

  /** @return whether there are more stones than fit, so the hand scrolls */
  public boolean scrolls() {
    return this.order.size() * 1.0 > MAX_WIDTH / MIN_SPACING + 1;
  }

  /** Scrolls the hand by some stones (negative: to the left). */
  public void scroll(int by) {
    if (this.scrolls()) {
      this.first = Math.max(0, Math.min(this.order.size() - SCROLL_VISIBLE, this.first + by));
      this.layout();
    }
  }

  /** @return whether a stage position is over the hand */
  public boolean isOver(double x, double y) {
    return Math.abs(x - this.cx) < MAX_WIDTH / 2 + 30 && Math.abs(y - this.cy) < 30;
  }

  /** @param onClick gets the stone and whether it was a right click */
  public void onClick(BiConsumer<Stone, Boolean> onClick) {
    this.onClick = onClick;
  }

  /** Shows exactly these stones, in this order: new ones fly in, missing ones go. */
  public void sync(List<Stone> hand) {
    for (Stone s : new ArrayList<>(this.sprites.keySet())) {
      if (!hand.contains(s)) {
        this.sprites.remove(s).remove();
      }
    }
    this.order.clear();
    this.order.addAll(hand);
    for (Stone s : hand) {
      if (!this.sprites.containsKey(s)) {
        StoneSprite sprite = new StoneSprite(s, this.theme);
        sprite.jumpTo(this.spawnX, this.spawnY);
        this.adopt(sprite);
      }
    }
    this.marked.retainAll(hand);
    if (this.selected != null && !hand.contains(this.selected)) {
      this.selected = null;
    }
    this.layout();
  }

  /** Takes a sprite into the hand (a new one, or one coming back from the grid). */
  public void adopt(StoneSprite sprite) {
    Stone s = sprite.stone();
    sprite.refreshCostume();      // back in the hand: the printed pips, ghost pips shimmering
    sprite.setDirection(90);
    sprite.setSize(100 * SCALE);
    sprite.setLayer(Layer.FOREGROUND);
    sprite.onClick(() -> this.onClick.accept(s, boneyard.game.ui.Input.isRight()));
    if (sprite.getStage() == null) {
      this.stage.add(sprite);
    }
    this.sprites.put(s, sprite);
    if (!this.order.contains(s)) {
      this.order.add(s);
    }
  }

  /** Hands the sprite of a stone over to the grid. */
  public StoneSprite release(Stone stone) {
    this.order.remove(stone);
    this.marked.remove(stone);
    if (this.selected == stone) {
      this.selected = null;
    }
    StoneSprite sprite = this.sprites.remove(stone);
    this.layout();
    return sprite;
  }

  public StoneSprite spriteOf(Stone stone) {
    return this.sprites.get(stone);
  }

  public Stone selected() {
    return this.selected;
  }

  public void select(Stone stone) {
    this.selected = stone;
    // a stone chosen while out of sight (by the keyboard) scrolls into view
    int i = this.order.indexOf(stone);
    if (stone != null && this.scrolls() && (i < this.first || i >= this.first + SCROLL_VISIBLE)) {
      this.first = Math.max(0, Math.min(this.order.size() - SCROLL_VISIBLE, i - SCROLL_VISIBLE / 2));
    }
    this.layout();
  }

  public Set<Stone> marked() {
    return this.marked;
  }

  public void toggleMark(Stone stone, int max) {
    if (!this.marked.remove(stone) && this.marked.size() < max) {
      this.marked.add(stone);
    }
    this.layout();
  }

  public void clearMarks() {
    this.marked.clear();
    this.layout();
  }

  /** @return the stone under the pointer, or null */
  public Stone hovered() {
    for (Stone s : this.order) {
      StoneSprite sprite = this.sprites.get(s);
      if (sprite != null && sprite.isVisible() && sprite.isTouchingMousePointer()) {
        return s;
      }
    }
    return null;
  }

  public List<Stone> order() {
    return this.order;
  }

  /** @return the x of the stone at this place in the hand */
  private double xOf(int i) {
    int n = this.order.size();
    if (!this.scrolls()) {
      double spacing = n <= 1 ? SPACING : Math.min(SPACING, MAX_WIDTH / (n - 1));
      return this.cx + (i - (n - 1) / 2.0) * spacing;
    }
    double spacing = (MAX_WIDTH - 2 * ARROW_ROOM) / (SCROLL_VISIBLE - 1);
    // stones out of sight wait, hidden, just beyond the arrows
    int slot = Math.max(-1, Math.min(SCROLL_VISIBLE, i - this.first));
    return this.cx + (slot - (SCROLL_VISIBLE - 1) / 2.0) * spacing;
  }

  private boolean shown(int i) {
    return !this.scrolls() || (i >= this.first && i < this.first + SCROLL_VISIBLE);
  }

  /** Spreads the stones out and lifts the selected one. */
  public void layout() {
    int n = this.order.size();
    boolean scrolls = this.scrolls();
    this.first = scrolls ? Math.max(0, Math.min(n - SCROLL_VISIBLE, this.first)) : 0;
    if (scrolls) {
      this.left.show();
      this.right.show();
      this.left.setEnabled(this.first > 0);
      this.right.setEnabled(this.first < n - SCROLL_VISIBLE);
    } else {
      this.left.hide();
      this.right.hide();
    }
    for (int i = 0; i < n; i++) {
      Stone s = this.order.get(i);
      StoneSprite sprite = this.sprites.get(s);
      if (sprite == null) {
        continue;
      }
      double y = this.cy;
      if (s == this.selected) {
        y += LIFT;
      } else if (this.marked.contains(s)) {
        y -= SINK;
      }
      sprite.setSelected(s == this.selected);
      sprite.setMarked(this.marked.contains(s));
      // a held (dragged) stone stays visible wherever it is
      if (this.shown(i) || s == this.selected) {
        sprite.show();
      } else {
        sprite.hide();
      }
      sprite.moveTo(this.xOf(i), y);
    }
  }

  /** Lifts hovered stones a little, every tick. */
  public void hover() {
    int n = this.order.size();
    for (int i = 0; i < n; i++) {
      Stone s = this.order.get(i);
      StoneSprite sprite = this.sprites.get(s);
      if (sprite != null && sprite.isHovered() && s != this.selected && this.shown(i)) {
        sprite.moveTo(this.xOf(i), this.cy + (this.marked.contains(s) ? -SINK : 0) + HOVER);
      }
    }
  }
}
