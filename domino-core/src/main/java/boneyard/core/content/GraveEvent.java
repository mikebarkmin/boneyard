package boneyard.core.content;

import boneyard.core.model.CellType;
import boneyard.core.model.Inlay;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.scoring.Pattern;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Something met on the way between two plots, like the unknown rooms of a dungeon map: a stranger
 * with an offer, a vault, a game of dice. Each event has two choices and can always be left
 * alone. It is seeded like everything else, so a shared seed meets the same events.
 *
 * <p>Texts live in the message files: {@code event.<id>.name}, {@code event.<id>.text},
 * {@code event.<id>.<option>} (the button), {@code event.<id>.<option>.desc} and the outcome
 * {@code event.<id>.<outcome>}.
 */
public enum GraveEvent {

  /** A grave robber trades: souls for an enchanted stone, or a heavy stone for souls. */
  GRAVE_ROBBER("buy", "sell") {
    @Override
    public boolean canChoose(int option, RunState run) {
      return option == 0 ? run.souls() >= 5 : run.bag().size() > 12;
    }

    @Override
    Outcome apply(int option, RunState run, Random random) {
      if (option == 0) {
        run.spend(5);
        Inlay[] good = {Inlay.GOLD, Inlay.LUCKY, Inlay.EMBER, Inlay.IRON, Inlay.WAKE};
        Stone stone = run.newStone(random.nextInt(7), random.nextInt(7));
        stone.setInlay(good[random.nextInt(good.length)]);
        run.bag().add(stone);
        return new Outcome("buy.done", stone.top(), stone.bottom(), stone.inlay());
      }
      Stone heavy = run.bag().stream().max(Comparator.comparingInt(Stone::pips)).orElseThrow();
      run.removeStone(heavy);
      run.addSouls(5);
      return new Outcome("sell.done", heavy.top(), heavy.bottom());
    }
  },
  /** A damp vault: let two stones rot (x2 Mult, but they may crumble) and find souls. */
  DAMP_VAULT("rot", "search") {
    @Override
    public boolean canChoose(int option, RunState run) {
      return option == 1 || plain(run).size() >= 2;
    }

    @Override
    Outcome apply(int option, RunState run, Random random) {
      if (option == 0) {
        List<Stone> plain = plain(run);
        Collections.shuffle(plain, random);
        for (int i = 0; i < 2; i++) {
          plain.get(i).setInlay(Inlay.ROTTEN);
        }
        run.addSouls(3);
        return new Outcome("rot.done");
      }
      int found = 1 + random.nextInt(4);
      run.addSouls(found);
      return new Outcome("search.done", found);
    }
  },
  /** The gravedigger: he buries your three lightest stones for free, or lends you a tool. */
  GRAVEDIGGER("dig", "tool") {
    @Override
    public boolean canChoose(int option, RunState run) {
      return option == 0 ? run.bag().size() > 14 : run.hasToolSlot();
    }

    @Override
    Outcome apply(int option, RunState run, Random random) {
      if (option == 0) {
        List<Stone> light = new ArrayList<>(run.bag());
        light.sort(Comparator.comparingInt(Stone::pips));
        for (Stone s : light.subList(0, 3)) {
          run.removeStone(s);
        }
        return new Outcome("dig.done");
      }
      List<ToolType> tools = run.availableTools();
      ToolType tool = tools.get(random.nextInt(tools.size()));
      run.addTool(tool);
      return new Outcome("tool.done", tool.id());
    }
  },
  /** Bone dice: wager half your souls on a single throw. */
  BONE_DICE("throw", "watch") {
    @Override
    public boolean canChoose(int option, RunState run) {
      return option == 1 || run.souls() >= 2;
    }

    @Override
    Outcome apply(int option, RunState run, Random random) {
      if (option == 0) {
        int stake = run.souls() / 2;
        if (random.nextBoolean()) {
          run.addSouls(stake);
          return new Outcome("throw.win", stake);
        }
        run.spend(stake);
        return new Outcome("throw.lose", stake);
      }
      run.addSouls(1);
      return new Outcome("watch.done");
    }
  },
  /** A vigil: buy candles for every plot to come, or pray for a pattern. */
  VIGIL("candles", "pray") {
    @Override
    public boolean canChoose(int option, RunState run) {
      return option == 1 || run.souls() >= 4;
    }

    @Override
    Outcome apply(int option, RunState run, Random random) {
      if (option == 0) {
        run.spend(4);
        run.cellUpgrades().add(CellType.BONUS);
        run.cellUpgrades().add(CellType.BONUS);
        return new Outcome("candles.done");
      }
      Pattern[] patterns = {Pattern.FIVES, Pattern.BERGEN, Pattern.CHAIN, Pattern.SPINNER, Pattern.LOCK,
          Pattern.DOUBLE_BERGEN, Pattern.BLANK_WALL, Pattern.MATADOR};
      Pattern p = patterns[random.nextInt(patterns.length)];
      run.levels().levelUp(p, 1);
      return new Outcome("pray.done", p.name());
    }
  },
  /** A wisp: follow it to a free charm, at the price of a burial for the rest of the run. */
  WISP("follow", "trap") {
    @Override
    public boolean canChoose(int option, RunState run) {
      return option == 0 ? run.hasRuleSlot() : run.souls() >= 3;
    }

    @Override
    Outcome apply(int option, RunState run, Random random) {
      if (option == 0) {
        HouseRule rule = run.randomCharm(random, false);
        if (rule == null) {
          return new Outcome("follow.lost");
        }
        run.addRule(rule);
        run.setKnocksBonus(run.knocksBonus() - 1);
        return new Outcome("follow.done", rule.id());
      }
      // trapped in a lantern, it becomes a wisp on every plot to come
      run.spend(3);
      run.cellUpgrades().add(CellType.GOLD);
      return new Outcome("trap.done");
    }
  },
  /** An open coffin: reach in (a good stone or a lost one), or close it with respect. */
  COFFIN("reach", "close") {
    @Override
    public boolean canChoose(int option, RunState run) {
      return true;
    }

    @Override
    Outcome apply(int option, RunState run, Random random) {
      if (option == 0) {
        if (random.nextInt(3) < 2) {
          Stone stone = run.newStone(random.nextInt(10), random.nextInt(10));
          stone.setInlay(Inlay.LUCKY);
          run.bag().add(stone);
          return new Outcome("reach.win", stone.top(), stone.bottom());
        }
        Stone lost = run.bag().get(random.nextInt(run.bag().size()));
        run.removeStone(lost);
        return new Outcome("reach.lose", lost.top(), lost.bottom());
      }
      run.addSouls(2);
      return new Outcome("close.done");
    }
  };

  /**
   * What happened, for the screen: the message key under {@code event.<id>.} and its values.
   * A value that is a pattern name, tool id or charm id is turned into its name by the game.
   */
  public record Outcome(String key, Object... args) {}

  private final String[] options;

  GraveEvent(String... options) {
    this.options = options;
  }

  public String id() {
    return this.name().toLowerCase();
  }

  /** @return the ids of the two choices */
  public List<String> options() {
    return List.of(this.options);
  }

  /** @return whether the run can take this choice now (enough souls, a free slot, stones to spare) */
  public abstract boolean canChoose(int option, RunState run);

  abstract Outcome apply(int option, RunState run, Random random);

  /** Takes a choice. Called by {@link RunState#resolveEvent}. */
  public Outcome choose(int option, RunState run, Random random) {
    if (!this.canChoose(option, run)) {
      throw new IllegalStateException("Cannot choose " + this.options[option] + " now");
    }
    return this.apply(option, run, random);
  }

  private static List<Stone> plain(RunState run) {
    return new ArrayList<>(run.bag().stream().filter(s -> s.inlay() == Inlay.NONE).toList());
  }
}
