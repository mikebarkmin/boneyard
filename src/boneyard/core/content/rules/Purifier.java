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

/** The first negative cells you cover each table turn into bonus cells. (tier I to IV: see {@link HouseRule}) */
public final class Purifier extends HouseRule {

  public Purifier() {
    super("purifier", Rarity.UNCOMMON);
  }

  private int used;

  private int cells() {
    return this.tiered(1, 2, 3, 5);
  }

  @Override
  public void onTableStart(TableState table) {
    this.used = 0;
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    if (ctx.isPreview()) {
      return;
    }
    for (PlacedStone s : ctx.stones()) {
      for (Pos p : List.of(s.first(), s.second())) {
        Cell cell = ctx.grid().cell(p);
        if (this.used < this.cells() && cell.type().isNegative()) {
          cell.setType(CellType.BONUS);
          this.used++;
          ctx.note(this.source(), p);
        }
      }
    }
  }
  @Override
  public Object[] state() {
    return new Object[] {this.cells()};
  }

  @Override
  protected void saveTo(Saved saved) {
    saved.used = this.used;
  }

  @Override
  protected void restoreFrom(Saved saved) {
    this.used = saved.used;
  }
}
