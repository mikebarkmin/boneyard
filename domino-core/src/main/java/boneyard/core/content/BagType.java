package boneyard.core.content;

import boneyard.core.model.Inlay;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.scoring.Pattern;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The starting bag of a run, like a starting deck. Old dominoes were carved from bone and ebony;
 * each bag is a set dug up from the boneyard, made of its own material (its stone theme).
 */
public enum BagType {
  /** Ivory bone with ebony pips: the standard 28 stones of a double-six set. */
  BONE("bone"),
  /**
   * Black ebony with bone pips, the old Spanish set: starts with the Matador's Code rule, but one
   * stone less in hand and higher score lines.
   */
  EBONY("ebony") {
    @Override
    public void setup(RunState run) {
      run.addRule(HouseRules.create("matador_code"));
      run.setHandBonus(-1);
      run.setTargetFactor(1.25);
    }
  },
  /** A grave robber's gilded set: four gold stones and cheaper shops, but higher score lines. */
  GILDED("gilded") {
    @Override
    public void setup(RunState run) {
      List<Stone> stones = new ArrayList<>(run.bag());
      Collections.shuffle(stones, run.random());
      for (int i = 0; i < 4; i++) {
        stones.get(i).setInlay(Inlay.GOLD);
      }
      run.setShopDiscount(1);
      run.setTargetFactor(1.15);
    }
  },
  /** Blood-red marrow: the Bergen patterns start at level 3 and an extra knock, but higher score lines. */
  MARROW("marrow") {
    @Override
    public void setup(RunState run) {
      run.levels().levelUp(Pattern.BERGEN, 2);
      run.levels().levelUp(Pattern.DOUBLE_BERGEN, 2);
      run.levels().levelUp(Pattern.LOCK, 2);
      run.setKnocksBonus(1);
      run.setTargetFactor(1.1);
    }
  },
  /** Pale ghost bone: Spinner starts at level 3 and an extra knock, but one stone less in hand. */
  GHOST("ghost") {
    @Override
    public void setup(RunState run) {
      run.levels().levelUp(Pattern.SPINNER, 2);
      run.setKnocksBonus(1);
      run.setHandBonus(-1);
    }
  },
  /**
   * The charnel house's double-nine: 55 stones up to nine pips. Big sums for Fives and big
   * points, but a bag that is hard to steer.
   */
  CHARNEL("charnel") {
    @Override
    public void setup(RunState run) {
      for (int a = 0; a <= 9; a++) {
        for (int b = Math.max(a, 7); b <= 9; b++) {
          run.bag().add(run.newStone(a, b));
        }
      }
      run.setTargetFactor(1.0);
    }
  },
  /**
   * A thin set of polished jet: only the 13 stones whose numbers differ by one at most. Every
   * stone matches its neighbours; the bag runs out fast, and Ossa starts with a gift of souls.
   */
  JET("jet") {
    @Override
    public void setup(RunState run) {
      run.bag().removeIf(s -> Math.abs(s.top() - s.bottom()) > 1);
      run.addSouls(4);
      run.setTargetFactor(1.45);
    }
  },
  /**
   * Ash-grey bone with a ghost pip on one half of every stone: each stone counts two numbers at
   * one end. One stone less in the hand and higher score lines.
   */
  ASH("ash") {
    @Override
    public void setup(RunState run) {
      for (Stone s : run.bag()) {
        boolean top = run.random().nextBoolean();
        if (top && s.top() < Stone.MAX_PIPS || s.bottom() >= Stone.MAX_PIPS) {
          s.setGhosts(1, 0);
        } else {
          s.setGhosts(0, 1);
        }
      }
      run.setHandBonus(-1);
      run.setTargetFactor(1.3);
    }
  };

  /** The folder of the stone pictures. */
  public final String theme;

  BagType(String theme) {
    this.theme = theme;
  }

  public String id() {
    return this.name().toLowerCase();
  }

  /** Changes a new run after the standard 28 stones were added. */
  public void setup(RunState run) {}
}
