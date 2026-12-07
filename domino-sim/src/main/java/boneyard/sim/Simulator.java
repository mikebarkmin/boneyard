package boneyard.sim;

import boneyard.core.content.BagType;
import boneyard.core.run.RunState;
import boneyard.core.run.TableOffer;
import boneyard.core.run.TableReward;
import boneyard.core.run.TableState;
import java.util.Locale;

/**
 * Plays many seeded runs with the {@link Bot} and prints how far it gets and how its scores
 * compare to the score lines. Usage: {@code mvn -pl domino-sim exec:java -Dexec.args="200 BONE"}.
 */
public final class Simulator {

  /** The depth every run is dug to: the fifth argument, 0 by default. */
  private static boneyard.core.content.Stake stake = boneyard.core.content.Stake.SURFACE;

  /** Starts a run with everything unlocked, as a player who has seen it all, and takes a keepsake. */
  private static RunState start(BagType bag, long seed, Bot bot) {
    RunState run = RunState.start(bag, seed, stake, java.util.Set.of());
    bot.chooseKeepsake(run);
    return run;
  }

  /** After a plot is won: the relic (after a boss), the shop, then on to the next plot and its event. */
  private static void between(RunState run, Bot bot) {
    if (!run.relicChoices().isEmpty()) {
      bot.chooseRelic(run);
    }
    bot.shop(run.openShop(), run);
    run.advance();
    bot.chooseEvent(run);
  }

  public static void main(String[] args) {
    int runs = args.length > 0 ? Integer.parseInt(args[0]) : 100;
    BagType bag = args.length > 1 ? BagType.valueOf(args[1]) : BagType.BONE;
    int beam = args.length > 2 ? Integer.parseInt(args[2]) : 6;
    String plan = args.length > 3 ? args[3] : "greedy";
    stake = boneyard.core.content.Stake.ofDepth(args.length > 4 ? Integer.parseInt(args[4]) : 0);
    if (plan.equals("all")) {
      // one compact line per strategy and bag: can several builds win?
      System.out.println("strategy  bag      win%  avg crypt  endless avg/max  top charms of the winners");
      for (Strategy st : Strategy.ALL) {
        for (BagType b : BagType.values()) {
          summary(runs, b, beam, st);
        }
      }
      return;
    }
    Strategy strategy = Strategy.ALL.stream().filter(st -> st.name().equals(plan)).findFirst().orElse(null);
    Bot bot = new Bot(beam, strategy);
    int halls = RunState.HALLS;
    int[] reachedHall = new int[halls + 2];
    double[] ratioSum = new double[halls * 3];
    int[] ratioCount = new int[halls * 3];
    int wins = 0;
    int endlessSum = 0;
    int endlessMax = 0;
    long start = System.currentTimeMillis();
    for (int i = 0; i < runs; i++) {
      RunState run = start(bag, 1000 + i, bot);
      while (!run.isOver()) {
        TableOffer offer = bot.chooseOffer(run);
        TableState table = run.startTable(offer);
        bot.playTable(table);
        int index = (run.hall() - 1) * 3 + offer.kind().ordinal();
        ratioSum[index] += (double) table.score() / table.target();
        ratioCount[index]++;
        TableReward reward = run.finishTable(table);
        if (!reward.won()) {
          break;
        }
        between(run, bot);
      }
      reachedHall[run.isWon() ? halls + 1 : run.hall()]++;
      if (run.isWon()) {
        wins++;
        // and how deep does it dig in endless mode?
        run.continueEndless();
        run.advance();
        while (!run.isOver()) {
          TableState table = run.startTable(bot.chooseOffer(run));
          bot.playTable(table);
          if (!run.finishTable(table).won()) {
            break;
          }
          between(run, bot);
        }
        endlessSum += run.hall();
        endlessMax = Math.max(endlessMax, run.hall());
      }
    }
    System.out.printf(Locale.ROOT, "depth %d: ", stake.depth());
    System.out.printf(Locale.ROOT, "%d runs with the %s bag in %.1f s, win rate %.1f%%%n", runs, bag,
        (System.currentTimeMillis() - start) / 1000.0, 100.0 * wins / runs);
    for (int h = 1; h <= halls; h++) {
      StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "hall %d: lost here %3d  score/target", h,
          reachedHall[h]));
      for (int k = 0; k < 3; k++) {
        int idx = (h - 1) * 3 + k;
        sb.append(ratioCount[idx] == 0 ? "     -" : String.format(Locale.ROOT, " %5.2f", ratioSum[idx] / ratioCount[idx]));
      }
      System.out.println(sb);
    }
    if (wins > 0) {
      System.out.printf(Locale.ROOT, "endless: the won runs dug down to crypt %.1f on average, %d at most%n",
          (double) endlessSum / wins, endlessMax);
    }
  }

  /** Plays {@code runs} runs with one strategy and prints one line. */
  private static void summary(int runs, BagType bag, int beam, Strategy strategy) {
    Bot bot = new Bot(beam, strategy);
    int wins = 0;
    int hallSum = 0;
    int endlessSum = 0;
    int endlessMax = 0;
    java.util.Map<String, Integer> held = new java.util.TreeMap<>();
    int[] keyHeld = {0};
    int[] keyHalls = {0};
    double[] keyFactor = {0};
    for (int i = 0; i < runs; i++) {
      RunState run = start(bag, 1000 + i, bot);
      playOn(run, bot);
      hallSum += run.isWon() ? RunState.HALLS + 1 : run.hall();
      // the build's key charm (the first of its list): held at the end, and how strong it grew
      String key = strategy.keyCharm();
      run.rules().stream().filter(r -> r.id().equals(key)).findFirst().ifPresent(r -> {
        keyHeld[0]++;
        keyHalls[0] += run.hall();
        keyFactor[0] += r.tier();
      });
      if (run.isWon()) {
        wins++;
        run.rules().forEach(r -> held.merge(r.id(), 1, Integer::sum));
        run.continueEndless();
        run.advance();
        playOn(run, bot);
        endlessSum += run.hall();
        endlessMax = Math.max(endlessMax, run.hall());
      }
    }
    String top = held.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(4)
        .map(e -> e.getKey() + " " + e.getValue()).collect(java.util.stream.Collectors.joining(", "));
    System.out.printf(Locale.ROOT, "%-9s %-7s %5.1f  %9.2f  %7s  key %s: held %3.0f%%, tier %.1f at crypt %.1f  | %s%n",
        strategy.name(), bag, 100.0 * wins / runs, (double) hallSum / runs, wins == 0 ? "-"
            : String.format(Locale.ROOT, "%.1f/%d", (double) endlessSum / wins, endlessMax), strategy.keyCharm(),
        100.0 * keyHeld[0] / runs, keyHeld[0] == 0 ? 0 : keyFactor[0] / keyHeld[0],
        keyHeld[0] == 0 ? 0 : (double) keyHalls[0] / keyHeld[0], top);
  }

  /** Plays plots until the run is lost or won. */
  private static void playOn(RunState run, Bot bot) {
    while (!run.isOver()) {
      TableState table = run.startTable(bot.chooseOffer(run));
      bot.playTable(table);
      if (!run.finishTable(table).won()) {
        return;
      }
      between(run, bot);
    }
  }
}
