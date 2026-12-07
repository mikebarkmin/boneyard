package boneyard.core.content.bosses;

import boneyard.core.content.Boss;
import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Pos;
import boneyard.core.run.TableState;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;
import java.util.Random;

/**
 * The final boss: fog hides half of the grid (with good and bad cells underneath), and every
 * play one pattern family is switched off. The next one is announced after each play. After
 * every play the fog grows back over three cells in front of the play.
 */
public final class BoneyardKing extends Boss {

  private static final Pattern[] TWISTS = {Pattern.FIVES, Pattern.BERGEN, Pattern.CHAIN, Pattern.SPINNER};

  private Pattern twist = Pattern.FIVES;

  public BoneyardKing() {
    super("king");
  }

  @Override
  public void onTableStart(TableState table) {
    Random random = table.random();
    CellType[] hidden = {CellType.CURSE, CellType.MINUS, CellType.BONUS, CellType.GOLD, CellType.NORMAL,
        CellType.NORMAL};
    for (Pos p : table.grid().positions()) {
      Cell cell = table.grid().cell(p);
      if (cell.type() == CellType.NORMAL && random.nextBoolean()) {
        cell.setFogged(true);
        cell.setType(hidden[random.nextInt(hidden.length)]);
      }
    }
    this.twist = TWISTS[random.nextInt(TWISTS.length)];
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    ctx.disable(this.twist);
    if (this.twist == Pattern.BERGEN) {
      ctx.disable(Pattern.DOUBLE_BERGEN);
      ctx.disable(Pattern.LOCK);
    }
  }

  @Override
  public void afterPlay(TableState table) {
    this.twist = TWISTS[table.random().nextInt(TWISTS.length)];
  }

  /** The fog grows back: three cells in front of the play. */
  @Override
  protected int moveSize() {
    return 3;
  }

  @Override
  protected void change(TableState table, Pos p) {
    CellType[] hidden = {CellType.CURSE, CellType.MINUS, CellType.BONUS, CellType.NORMAL};
    Cell cell = table.grid().cell(p);
    cell.setType(hidden[table.random().nextInt(hidden.length)]);
    cell.setFogged(true);
  }

  /** @return the pattern switched off in the next play, to show to the player */
  public Pattern twist() {
    return this.twist;
  }
}
