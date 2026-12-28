package boneyard.game.stages;

import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.TableState;
import boneyard.game.I18n;
import boneyard.game.Names;
import boneyard.game.Style;
import boneyard.game.ui.Overlay;
import boneyard.game.view.StoneSprite;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Shows every stone in the bag. During a table, stones that are not in the boneyard any more are
 * dimmed. In the shop the player picks a stone here: to grind it away or to enchant it.
 */
final class BagOverlay {

  static final double WIDTH = 520;
  static final double HEIGHT = 328;
  private static final int PER_ROW = 15;
  private static final double GAP_X = 24;
  private static final double GAP_Y = 46;

  private BagOverlay() {}

  static void show(BaseStage stage, Overlay overlay, RunState run, TableState table, Consumer<Stone> pick,
      Runnable close) {
    show(stage, overlay, run, table, I18n.t(pick == null ? "bag.title" : "bag.pick"), pick, close);
  }

  /** @param title what the player is asked, e.g. which stone gets an enchantment */
  static void show(BaseStage stage, Overlay overlay, RunState run, TableState table, String title,
      Consumer<Stone> pick, Runnable close) {
    overlay.title(title, 134, Style.BRASS_LIGHT);
    overlay.label(I18n.t("bag.count", run.bag().size(), table == null ? run.bag().size()
        : table.drawPile().size()), 0, 112, Style.TEXT, Style.MUTED);
    List<Stone> stones = new ArrayList<>(run.bag());
    stones.sort(Comparator.comparingInt(Stone::pips).thenComparingInt(s -> Math.min(s.top(), s.bottom())));
    for (int i = 0; i < stones.size(); i++) {
      Stone s = stones.get(i);
      int row = i / PER_ROW;
      int col = i % PER_ROW;
      int inRow = Math.min(PER_ROW, stones.size() - row * PER_ROW);
      double x = Math.round((col - (inRow - 1) / 2.0) * GAP_X);
      double y = 74 - row * GAP_Y;
      StoneSprite sprite = new StoneSprite(s, run.bagType().theme);
      sprite.jumpTo(x, y);
      if (table != null && !table.drawPile().contains(s)) {
        sprite.setTransparency(65);
      }
      sprite.onClick(() -> {
        if (pick != null) {
          pick.accept(s);
        }
      });
      overlay.add(sprite);
      overlay.hint(x, y, 20, 40, Names.stoneTitle(s), Names.stoneBody(s));
    }
    overlay.button(I18n.t("button.close"), 0, -136, 100, close);
  }
}
