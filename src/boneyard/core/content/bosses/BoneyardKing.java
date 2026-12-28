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
 * every play the fog grows back over three cells in front of the play. He takes his tribute three
 * times; in his third stage, his true form, two patterns are off every play.
 */
public final class BoneyardKing extends Boss {

  private static final Pattern[] TWISTS = {Pattern.FIVES, Pattern.BERGEN, Pattern.CHAIN, Pattern.SPINNER};

  private Pattern twist = Pattern.FIVES;
  /** In his third stage a second pattern is off as well; null before. */
  private Pattern second;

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
    this.second = null;
  }

  @Override
  public void beforeScoring(ScoreContext ctx) {
    for (Pattern p : this.twists()) {
      ctx.disable(p);
      if (p == Pattern.BERGEN) {
        ctx.disable(Pattern.DOUBLE_BERGEN);
        ctx.disable(Pattern.LOCK);
      }
    }
  }

  /** The next play's twist: one pattern, two different ones in his third stage. */
  @Override
  public void afterPlay(TableState table) {
    this.twist = TWISTS[table.random().nextInt(TWISTS.length)];
    this.second = null;
    if (table.phase() >= 3) {
      int other = table.random().nextInt(TWISTS.length - 1);
      this.second = TWISTS[other >= java.util.Arrays.asList(TWISTS).indexOf(this.twist) ? other + 1 : other];
    }
  }

  /**
   * The final boss takes its tribute three times. Each line is x1.2 the crypt's line: in the
   * simulation he is then the hardest fight of a run (71 % won by the bot, against 80 % at two
   * lines of x1.5), and runs are won 22 % of the time instead of 24 %.
   */
  @Override
  public int lines() {
    return 3;
  }

  @Override
  public double targetFactor() {
    return 1.2;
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

  /** @return the patterns switched off in the next play: one, or two in his third stage */
  public java.util.List<Pattern> twists() {
    return this.second == null ? java.util.List.of(this.twist) : java.util.List.of(this.twist, this.second);
  }

  @Override
  protected void saveTo(Saved saved) {
    saved.twist = this.twist;
    saved.second = this.second;
  }

  @Override
  protected void restoreFrom(Saved saved) {
    this.twist = saved.twist == null ? Pattern.FIVES : saved.twist;
    this.second = saved.second;
  }
}
