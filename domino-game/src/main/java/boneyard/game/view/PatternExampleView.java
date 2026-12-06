package boneyard.game.view;

import boneyard.core.model.Grid;
import boneyard.core.model.OpenEnd;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.PatternExamples;
import boneyard.game.Assets;
import boneyard.game.I18n;
import boneyard.game.Style;
import boneyard.game.ui.Label;
import boneyard.game.ui.Overlay;
import boneyard.game.ui.Panel;
import boneyard.game.ui.TextWrap;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.openpatch.scratch.Sprite;
import org.openpatch.scratch.Text;
import org.openpatch.scratch.TextAlign;

/**
 * What a pattern looks like: its example board ({@link PatternExamples}) drawn small inside a
 * window, the stones of the play bright and the earlier ones dimmed, rings on the open ends, and
 * the numbers that make the pattern written out under it.
 */
public final class PatternExampleView {

  private static final double CELL = 40;
  private static final int SCALE = 2;
  private final List<Sprite> sprites = new ArrayList<>();
  private final List<Text> texts = new ArrayList<>();

  public PatternExampleView(Overlay overlay, Pattern pattern, String theme, double cx, double cy, double width) {
    PatternExamples.Example example = PatternExamples.of(pattern);
    Grid grid = example.grid();
    double w = grid.width() * CELL;
    double h = grid.height() * CELL;
    this.sprites.add(overlay.add(new Panel("panel_dark", cx, cy, w + 8, h + 8)));
    for (Pos p : grid.positions()) {
      Sprite cell = new CellSprite(p, x(cx, grid, p), y(cy, grid, p), boneyard.game.view.BoardStyle.YARD, SCALE);
      cell.disableHitbox();
      this.sprites.add(overlay.add(cell));
    }
    for (PlacedStone placed : grid.placed()) {
      StoneSprite stone = new StoneSprite(placed.stone(), theme);
      stone.disableHitbox();
      stone.setSize(100 * SCALE);
      GridView.orient(stone, placed.placement());
      Pos a = placed.first();
      Pos b = placed.second();
      stone.jumpTo((x(cx, grid, a) + x(cx, grid, b)) / 2, (y(cy, grid, a) + y(cy, grid, b)) / 2);
      // this play bright, the stones laid before it dimmed
      if (!example.play().contains(placed)) {
        stone.setTransparency(45);
      }
      this.sprites.add(overlay.add(stone));
    }
    for (OpenEnd end : grid.ends()) {
      Sprite ring = new Sprite();
      ring.addCostume("end", Assets.endMarker());
      ring.setSize(100 * SCALE);
      ring.setPosition(x(cx, grid, end.pos()), y(cy, grid, end.pos()));
      ring.disableHitbox();
      this.sprites.add(overlay.add(ring));
    }
    double ty = cy - h / 2 - 20;
    String caption = caption(pattern, example);
    double captionHeight = TextWrap.layout(caption, Style.TEXT, width).height();
    this.texts.add(overlay.add(new Label(I18n.t("patterns.example.play"), cx, cy + h / 2 + 47, Style.TEXT,
        Style.MUTED, TextAlign.CENTER, width)));
    this.texts.add(overlay.add(new Label(caption, cx, ty, Style.TEXT, Style.BRASS_LIGHT, TextAlign.CENTER, width)));
    this.texts.add(overlay.add(new Label(boneyard.game.Names.patternDesc(pattern), cx, ty - captionHeight - 4,
        Style.TEXT, Style.BONE, TextAlign.CENTER, width)));
  }

  /** The numbers that make the pattern: the open ends and their sum, a joint of 7, an empty hand. */
  private static String caption(Pattern pattern, PatternExamples.Example example) {
    return switch (pattern) {
      case CHAIN -> I18n.t("patterns.example.chain", example.play().size());
      case MATADOR -> I18n.t("patterns.example.seven", example.play().get(0).attachedTo().valueAt(
          example.play().get(0).placement().end().pos()), example.play().get(0).placement().firstValue());
      case DOMINO -> I18n.t("patterns.example.empty");
      case SPINNER -> I18n.t("patterns.example.count", example.grid().ends().size());
      default -> {
        List<OpenEnd> ends = example.grid().ends();
        String sum = ends.stream().map(e -> Integer.toString(e.value())).collect(Collectors.joining(" + "));
        yield I18n.t("patterns.example.ends", sum + " = " + example.grid().endSum());
      }
    };
  }

  private static double x(double cx, Grid grid, Pos p) {
    return cx + (p.x() - (grid.width() - 1) / 2.0) * CELL;
  }

  private static double y(double cy, Grid grid, Pos p) {
    return cy - (p.y() - (grid.height() - 1) / 2.0) * CELL;
  }

  /** Takes the example away, to show another. */
  public void remove() {
    this.sprites.forEach(Sprite::remove);
    this.texts.forEach(Text::remove);
  }

}
