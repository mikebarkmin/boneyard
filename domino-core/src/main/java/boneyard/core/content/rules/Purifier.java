package boneyard.core.content.rules;

import boneyard.core.content.HouseRule;
import boneyard.core.content.Rarity;
import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.PlacedStone;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import boneyard.core.scoring.ScoreContext;
import java.util.List;

/** The first negative cell you cover each table turns into a bonus cell. */
public final class Purifier extends HouseRule {

  public Purifier() {
    super("purifier", Rarity.UNCOMMON);
  }

  private boolean used;

  @Override
  public void onTableStart(TableState table) {
    this.used = false;
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    if (ctx.isPreview()) {
      return;
    }
    for (PlacedStone s : ctx.stones()) {
      for (Pos p : List.of(s.first(), s.second())) {
        Cell cell = ctx.grid().cell(p);
        if (!this.used && cell.type().isNegative()) {
          cell.setType(CellType.BONUS);
          this.used = true;
          ctx.note(this.source(), p);
        }
      }
    }
  }
}
