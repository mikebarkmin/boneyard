package boneyard.game.stages;

import boneyard.core.content.BagType;
import boneyard.core.content.Bosses;
import boneyard.core.content.HouseRules;
import boneyard.core.content.Layouts;
import boneyard.core.content.TableModifier;
import boneyard.core.content.ToolType;
import boneyard.core.model.Placement;
import boneyard.core.model.Stone;
import boneyard.core.run.RunState;
import boneyard.core.run.TableKind;
import boneyard.core.run.TableOffer;
import boneyard.core.run.TableState;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;

/**
 * A debug tour ({@code --tour}): shows every screen in turn, with a few greedy moves already
 * played, so all screens can be checked (or screenshotted) without clicking through a run.
 * Steps 0 to 10 are the screens, 11 to 20 the board of every boss, 21 a big play scoring (soul
 * fire), 22 the crypt choice deep in endless mode, 23 a stone held where it would break a joint,
 * 24 to 41 windows, hands and the tutorial (see the comments below), 42 the keepsakes, 43 a boss's
 * relics, 44 to 50 every event, 51 to 53 the collection (charms, feats, history), 54 a plot deep
 * down with a relic held.
 *
 * <p>The tour never saves the profile: its runs do not end up in the player's history.
 */
public final class Tour {

  private static final double SECONDS = 5;

  private Tour() {}

  public static void start() {
    Thread thread = new Thread(Tour::run, "tour");
    thread.setDaemon(true);
    thread.start();
  }

  private static void run() {
    boneyard.game.Session.profile.readOnly = true;
    List<Supplier<Stage>> steps = new ArrayList<>();
    steps.add(TitleStage::new);
    steps.add(BagSelectStage::new);
    steps.add(() -> new TableChoiceStage(newRun()));
    steps.add(() -> {
      RunState run = newRun();
      TableState table = run.startTable(run.offers().get(0));
      greedy(table, 3);
      table.play();
      greedy(table, 2);
      return new TableStage(run, table);
    });
    steps.add(() -> {
      RunState run = newRun();
      TableState table = run.startTable(new TableOffer(TableKind.BOSS, TableModifier.PLAIN, Bosses.create("king"),
          Layouts.OPEN, 7500, 5));
      greedy(table, 3);
      table.play();
      TableStage stage = new TableStage(run, table);
      stage.showPatterns();
      stage.tourTooltip = new String[] {boneyard.game.Names.pattern(boneyard.core.scoring.Pattern.CHAIN),
          boneyard.game.Names.patternDesc(boneyard.core.scoring.Pattern.CHAIN)};
      return stage;
    });
    steps.add(() -> {
      RunState run = newRun();
      TableState table = run.startTable(new TableOffer(TableKind.BOSS, TableModifier.PLAIN, Bosses.create("frost"),
          Layouts.OPEN, 900, 5));
      greedy(table, 3);
      table.play();
      return new TableStage(run, table);
    });
    steps.add(() -> {
      RunState run = newRun();
      run.addSouls(40);
      // charms of higher tiers, numbered in their slots
      run.rules().get(0).withTier(2);
      run.rules().get(1).withTier(3);
      // the first charm held from an earlier visit: its padlock is closed; one of its kind is
      // already in a slot, so the card says they merge
      boneyard.core.run.Shop open = run.openShop();
      open.toggleHold(0);
      if (open.spots().get(0) instanceof boneyard.core.run.ShopItem.RuleItem r) {
        run.addRule(HouseRules.create(r.rule().id()).withTier(r.rule().tier()));
      }
      return new ShopStage(run);
    });
    steps.add(() -> {
      RunState run = newRun();
      run.addSouls(40);
      ShopStage shop = new ShopStage(run);
      shop.openFirstEnchantment();
      return shop;
    });
    steps.add(() -> new GameOverStage(newRun(), true));
    steps.add(HowToStage::new);
    steps.add(() -> new SettingsStage(TitleStage::new));
    // then every boss's own place, a little faster (steps 11 to 20)
    for (String id : List.of("mason", "accountant", "matador", "purist", "hoarder", "mirror", "gambler",
        "collapse", "king", "frost")) {
      steps.add(() -> {
        RunState run = newRun();
        TableState table = run.startTable(new TableOffer(TableKind.BOSS, TableModifier.PLAIN, Bosses.create(id),
            Layouts.OPEN, 900, 5));
        greedy(table, 3);
        table.play();
        return new TableStage(run, table);
      });
    }
    steps.add(() -> {
      RunState run = newRun();
      run.addRule(HouseRules.create("grave_choir"));
      run.levels().levelUp(boneyard.core.scoring.Pattern.FIVES, 4);
      run.levels().levelUp(boneyard.core.scoring.Pattern.CHAIN, 4);
      run.levels().levelUp(boneyard.core.scoring.Pattern.BERGEN, 4);
      TableState table = run.startTable(new TableOffer(TableKind.FIRST, TableModifier.PLAIN, null,
          Layouts.OPEN, 300, 3));
      greedy(table, 3);
      TableStage stage = new TableStage(run, table);
      stage.tourPlayAfter = 30;
      return stage;
    });
    steps.add(() -> {
      RunState run = newRun();
      for (int i = 0; i < RunState.HALLS * 3; i++) {
        winNext(run);
      }
      run.continueEndless();
      run.advance();
      for (int i = 0; i < 4; i++) {
        winNext(run);
      }
      return new TableChoiceStage(run);
    });
    steps.add(() -> {
      RunState run = newRun();
      TableState table = run.startTable(run.offers().get(0));
      greedy(table, 2);
      table.play();
      TableStage stage = new TableStage(run, table);
      stage.tourShowBrokenGhost();
      return stage;
    });
    steps.add(() -> {
      // 24: ghost pips stay visible on the board, even after a joint uses them.
      RunState run = newRun();
      TableState table = run.startTable(run.offers().get(0));
      for (int i = 0; i < 3; i++) {
        table.hand().get(i).addGhostPip();
      }
      Stone first = table.hand().get(0);
      table.stage(table.legalMoves(first).stream()
          .filter(p -> p.first().x() == 3 && p.first().y() == 2).findFirst().orElseThrow());
      table.hand().stream().flatMap(stone -> table.legalMoves(stone).stream())
          .filter(p -> p.endValue() > p.end().value()).findFirst().ifPresent(table::stage);
      table.play();
      return new TableStage(run, table);
    });
    for (boolean won : new boolean[] {true, false}) {
      steps.add(() -> {
        // 25 and 26: the window after a plot, won and lost
        RunState run = newRun();
        TableState table = run.startTable(run.offers().get(0));
        greedy(table, 2);
        table.play();
        TableStage stage = new TableStage(run, table);
        stage.tourShowResult(won);
        return stage;
      });
    }
    for (boneyard.core.scoring.Pattern pattern : boneyard.core.scoring.Pattern.values()) {
      steps.add(() -> {
        // 27 to 35: the patterns window, showing each example in turn
        RunState run = newRun();
        TableState table = run.startTable(run.offers().get(0));
        TableStage stage = new TableStage(run, table);
        stage.showPatterns();
        stage.tourShowPattern(pattern.ordinal());
        return stage;
      });
    }
    for (int extra : new int[] {1, 3}) {
      steps.add(() -> {
        // 36 and 37: a hand of 8 (closer together) and of 10 (scrolls)
        RunState run = newRun();
        run.setHandBonus(extra);
        return new TableStage(run, run.startTable(run.offers().get(0)));
      });
    }
    steps.add(() -> {
      // 38: the pause menu
      RunState run = newRun();
      TableStage stage = new TableStage(run, run.startTable(run.offers().get(0)));
      stage.showMenu();
      return stage;
    });
    for (int lesson = 0; lesson < 3; lesson++) {
      int k = lesson;
      steps.add(() -> {
        // 39 to 41: the tutorial, at its start, with the Fives laid, after the first play
        RunState run = boneyard.core.run.Tutorial.run();
        TableState table = boneyard.core.run.Tutorial.table(run);
        if (k >= 1) {
          Stone s = table.hand().stream().filter(x -> x.top() + x.bottom() == 7 && (x.top() == 5 || x.bottom() == 5))
              .findFirst().orElseThrow();
          table.stage(table.legalMoves(s).stream().filter(p -> !p.join().isBroken() && p.firstValue() == 5)
              .findFirst().orElseThrow());
        }
        if (k >= 2) {
          table.play();
        }
        TableStage stage = new TableStage(run, table);
        stage.startTutorial();
        return stage;
      });
    }
    // the choices on the way (24 to 32)
    steps.add(() -> new KeepsakeStage(newRun()));
    steps.add(() -> {
      RunState run = newRun();
      winNext(run);
      winNext(run);
      TableState boss = run.startTable(run.offers().get(0));
      boss.debugWin();
      run.finishTable(boss);
      return new RelicStage(run);
    });
    for (boneyard.core.content.GraveEvent e : boneyard.core.content.GraveEvent.values()) {
      steps.add(() -> {
        RunState run = newRun();
        run.addSouls(8);
        run.setEvent(e);
        return new EventStage(run);
      });
    }
    // the collection (33 to 35)
    for (String tab : List.of("rules", "achievements", "history")) {
      steps.add(() -> {
        CollectionStage stage = new CollectionStage();
        stage.showTab(tab);
        return stage;
      });
    }
    // deep down, with a relic (36)
    steps.add(() -> {
      RunState run = RunState.start(BagType.ASH, 42, boneyard.core.content.Stake.NARROW_GRAVE, java.util.Set.of());
      run.setRelic(boneyard.core.content.relics.Relics.create("keystone"));
      run.addRule(HouseRules.create("clockwork"));
      TableState table = run.startTable(run.offers().get(1));
      greedy(table, 2);
      return new TableStage(run, table);
    });
    // step 55: Ossa's window to level any pattern
    steps.add(() -> {
      RunState run = newRun();
      run.addSouls(30);
      ShopStage shop = new ShopStage(run);
      shop.openLevels();
      return shop;
    });
    // step 56: a boss enters (the mirror), with the Frozen Heart's frost at the edges
    steps.add(() -> {
      RunState run = newRun();
      run.setRelic(boneyard.core.content.relics.Relics.create("frozen_heart"));
      TableState table = run.startTable(new TableOffer(TableKind.BOSS, TableModifier.PLAIN, Bosses.create("mirror"),
          Layouts.OPEN, 900, 5));
      TableStage stage = new TableStage(run, table);
      stage.tourHoldIntro();
      return stage;
    });
    // step 57: a plot with the Hoarder's Sack: gold glints at the edges
    steps.add(() -> {
      RunState run = newRun();
      run.setRelic(boneyard.core.content.relics.Relics.create("sack"));
      TableState table = run.startTable(run.offers().get(0));
      greedy(table, 2);
      return new TableStage(run, table);
    });
    // -Dtour.from=21 starts at a later step
    for (int i = Integer.getInteger("tour.from", 0); i < steps.size(); i++) {
      Supplier<Stage> step = steps.get(i);
      Stage stage = step.get();
      System.out.println("TOUR " + i + " " + stage.getClass().getSimpleName());
      Window.getInstance().setStage(stage);
      try {
        // the big play (21) needs longer: the whole combo plays out
        Thread.sleep((long) ((i == 21 ? 11 : SECONDS) * 1000));
      } catch (InterruptedException e) {
        return;
      }
    }
    System.out.println("TOUR END");
  }

  private static void winNext(RunState run) {
    TableState table = run.startTable(run.offers().get(0));
    table.debugWin();
    run.finishTable(table);
    run.advance();
  }

  private static RunState newRun() {
    RunState run = RunState.start(BagType.BONE, 42);
    run.addRule(HouseRules.create("clockwork"));
    run.addRule(HouseRules.create("snake_eyes"));
    run.addRule(HouseRules.create("all_threes"));
    run.addTool(ToolType.CHISEL);
    return run;
  }

  /** Stages up to n stones, each time the one that previews best. */
  private static void greedy(TableState table, int n) {
    for (int k = 0; k < n && table.canStage(); k++) {
      Placement best = null;
      long bestScore = -1;
      for (Stone s : new ArrayList<>(table.hand())) {
        for (Placement p : table.legalMoves(s)) {
          table.stage(p);
          long score = table.preview().total();
          table.unstage();
          if (score > bestScore) {
            bestScore = score;
            best = p;
          }
        }
      }
      if (best == null) {
        return;
      }
      table.stage(best);
    }
  }
}
