package boneyard.core.content;

import boneyard.core.model.Cell;
import boneyard.core.model.CellType;
import boneyard.core.model.Pos;
import boneyard.core.model.Stone;
import boneyard.core.rules.JoinRules;
import boneyard.core.run.TableState;
import boneyard.core.scoring.Pattern;
import boneyard.core.scoring.ScoreContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The twist of a normal table, chosen by the player before it starts (one of two offers). Most
 * trade a harder score line for more souls or helpful cells; the later ones change how the plot is
 * played: hidden cells, a stone already in the ground, joints of seven, silent Bergen.
 */
public enum TableModifier implements Effect {
  PLAIN(1.0, 0),
  RICH(1.3, 3),
  TIGHT(1.0, 4) {
    @Override
    public int playsDelta() {
      return -1;
    }
  },
  WALLED(1.0, 2) {
    @Override
    public void onTableStart(TableState table) {
      Layouts.overlayWalls(table.grid(), Layouts.PILLARS);
    }
  },
  PAINTED(1.25, 0) {
    @Override
    public void onTableStart(TableState table) {
      table.scatter(CellType.BONUS, 4);
    }
  },
  GOLDEN(1.15, 0) {
    @Override
    public void onTableStart(TableState table) {
      table.scatter(CellType.GOLD, 3);
    }
  },
  GENEROUS(1.2, 0) {
    @Override
    public int knocksDelta() {
      return 2;
    }
  },
  /** Mist: ten cells are hidden until a stone lands on them. */
  FOGGY(1.0, 2) {
    @Override
    public void onTableStart(TableState table) {
      List<Pos> free = new ArrayList<>();
      for (Pos p : table.grid().positions()) {
        Cell c = table.grid().cell(p);
        if (c.isFree() && c.type() != CellType.WALL) {
          free.add(p);
        }
      }
      Collections.shuffle(free, table.random());
      for (int i = 0; i < 10 && i < free.size(); i++) {
        table.grid().cell(free.get(i)).setFogged(true);
      }
    }
  },
  /** An old grave: a stone from no bag already lies in the middle; build on it. */
  SETTLED(1.0, 2) {
    @Override
    public void onTableStart(TableState table) {
      int a = table.random().nextInt(7);
      int b = table.random().nextInt(7);
      table.layOldStone(new Stone(-2, a, b));
    }
  },
  /** A Matador's night: joints may also sum to 7 on this plot. */
  SEVENS(1.15, 0) {
    @Override
    public JoinRules joinRules(JoinRules rules) {
      return rules.withSeven(true);
    }
  },
  /** A silent plot: Bergen, Double Bergen and Lock score nothing, but it pays well. */
  HUSHED(1.0, 4) {
    @Override
    public void beforeScoring(ScoreContext ctx) {
      ctx.disable(Pattern.BERGEN);
      ctx.disable(Pattern.DOUBLE_BERGEN);
      ctx.disable(Pattern.LOCK);
    }
  },
  /** Two haunts on the grid: stones on them trigger twice. */
  ECHOING(1.25, 0) {
    @Override
    public void onTableStart(TableState table) {
      table.scatter(CellType.ECHO, 2);
    }
  };

  public final double targetFactor;
  public final int rewardBonus;

  TableModifier(double targetFactor, int rewardBonus) {
    this.targetFactor = targetFactor;
    this.rewardBonus = rewardBonus;
  }

  public String id() {
    return this.name().toLowerCase();
  }
}
