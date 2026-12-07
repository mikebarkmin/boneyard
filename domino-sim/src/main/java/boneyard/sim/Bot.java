package boneyard.sim;

import boneyard.core.content.HouseRule;

import boneyard.core.model.Placement;
import boneyard.core.model.Stone;
import boneyard.core.run.ShopItem;
import boneyard.core.run.Shop;
import boneyard.core.run.TableOffer;
import boneyard.core.run.TableState;
import boneyard.core.run.RunState;
import boneyard.core.scoring.Pattern;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A simple greedy player. Each play it runs a beam search over the stones it could stage and
 * picks the sequence with the best preview score. It is not smart, but it is consistent, which is
 * what balancing needs: if the bot wins 30% of the time, a human wins more.
 */
public final class Bot {

  private final int beam;
  /** What it buys; null: everything it can afford (the old greedy shopper). */
  private final Strategy strategy;

  public Bot(int beam) {
    this(beam, null);
  }

  public Bot(int beam, Strategy strategy) {
    this.beam = beam;
    this.strategy = strategy;
  }

  /**
   * One staged sequence of placements, the score it previews, and its rank: the score plus what
   * the seals it breaks are worth to the bot.
   */
  private record Line(List<Placement> moves, long score, long rank) {}

  /**
   * A boss's seal is worth a tenth of the score line: a skipped move, and with the last one the
   * boss's rule lifted. The last seal is worth twice as much.
   */
  private static long sealValue(TableState table, List<Placement> moves) {
    if (table.boss() == null || table.boss().isBroken()) {
      return 0;
    }
    List<boneyard.core.model.Pos> seals = table.boss().seals();
    long hits = moves.stream().flatMap(m -> java.util.stream.Stream.of(m.first(), m.second()))
        .filter(seals::contains).distinct().count();
    if (hits == 0) {
      return 0;
    }
    long value = hits * table.target() / 10;
    return hits >= seals.size() ? value * 2 : value;
  }

  public TableOffer chooseOffer(RunState run) {
    // prefer the table with the better reward per score line
    return run.offers().stream()
        .max(Comparator.comparingDouble(o -> (o.reward() + 2.0) / o.target()))
        .orElseThrow();
  }

  public void playTable(TableState table) {
    while (!table.isOver()) {
      Line best = this.bestLine(table);
      if (best == null || best.moves().isEmpty()) {
        if (table.canKnock()) {
          table.knock(this.worstStones(table));
        } else {
          table.pass();
        }
        continue;
      }
      // With the Sifter, bury early if the current line cannot clear the plot and we can
      // keep all the stones for that line. Later plays benefit from the same burial.
      if (table.canKnock() && table.playsLeft() > 1 && best.score() < table.target() - table.score()
          && table.run().rules().stream().anyMatch(rule -> rule.id().equals("grave_sifter"))) {
        List<Stone> reserved = best.moves().stream().map(Placement::stone).toList();
        List<Stone> toBury = this.worstStones(table, reserved);
        if (!toBury.isEmpty()) {
          table.knock(toBury);
          continue;
        }
      }
      // knock first when the best play is weak and knocks are left
      if (table.canKnock() && best.score() * table.playsLeft() < (table.target() - table.score()) / 2
          && table.knocksLeft() > 1) {
        table.knock(this.worstStones(table));
        continue;
      }
      for (Placement p : best.moves()) {
        table.stage(this.rebind(table, p));
      }
      table.play();
    }
  }

  /**
   * A remembered placement points at the open end, and so at the stone, of the search that found
   * it. Staged again later, it must use today's end, or the stones of a line no longer know each
   * other (and Chain never scores): look up the same spot among the current legal moves.
   */
  private Placement rebind(TableState table, Placement p) {
    for (Placement q : table.legalMoves(p.stone())) {
      if (q.first().equals(p.first()) && q.second().equals(p.second()) && q.firstValue() == p.firstValue()
          && (q.end() == null) == (p.end() == null) && (q.end() == null || q.end().pos().equals(p.end().pos()))) {
        return q;
      }
    }
    return p;
  }

  private Line bestLine(TableState table) {
    List<Line> frontier = List.of(new Line(List.of(), 0, 0));
    Line best = null;
    for (int depth = 0; depth < table.maxPerPlay(); depth++) {
      List<Line> next = new ArrayList<>();
      for (Line line : frontier) {
        for (Placement p : line.moves()) {
          table.stage(this.rebind(table, p));
        }
        List<Stone> hand = new ArrayList<>(table.hand());
        for (Stone s : hand) {
          for (Placement move : sample(table.legalMoves(s))) {
            table.stage(move);
            long score = table.preview().total();
            table.unstage();
            List<Placement> moves = new ArrayList<>(line.moves());
            moves.add(move);
            next.add(new Line(moves, score, score + sealValue(table, moves)));
          }
        }
        for (int i = 0; i < line.moves().size(); i++) {
          table.unstage();
        }
      }
      if (next.isEmpty()) {
        break;
      }
      next.sort(Comparator.comparingLong(Line::rank).reversed());
      frontier = next.subList(0, Math.min(this.beam, next.size()));
      if (best == null || frontier.get(0).rank() > best.rank()) {
        best = frontier.get(0);
      }
    }
    return best;
  }

  /**
   * The first stone has hundreds of spots, and every stone has many broken joints: try every clean
   * joint, but only some of the rest.
   */
  private static List<Placement> sample(List<Placement> all) {
    List<Placement> clean = all.stream().filter(p -> !p.join().isBroken()).toList();
    List<Placement> broken = all.stream().filter(p -> p.join().isBroken()).toList();
    List<Placement> result = new ArrayList<>(clean.size() > 24 ? spread(clean, 24) : clean);
    result.addAll(spread(broken, 6));
    return result;
  }

  private static List<Placement> spread(List<Placement> moves, int max) {
    if (moves.size() <= max) {
      return moves;
    }
    List<Placement> result = new ArrayList<>();
    int step = Math.max(1, moves.size() / max);
    for (int i = 0; i < moves.size(); i += step) {
      result.add(moves.get(i));
    }
    return result;
  }

  private List<Stone> worstStones(TableState table) {
    return this.worstStones(table, List.of());
  }

  private List<Stone> worstStones(TableState table, List<Stone> reserved) {
    List<Stone> hand = new ArrayList<>(table.hand());
    hand.removeAll(reserved);
    hand.sort(Comparator.comparingInt(s -> table.legalMoves(s).size() * 10 + s.pips()));
    return hand.subList(0, Math.min(TableState.MAX_KNOCK, hand.size()));
  }

  // ---- the choices on the way -------------------------------------------------------------

  /** The relics it likes best first: plain power before conditions it may not meet. */
  private static final List<String> RELICS = List.of("crown", "keystone", "sack", "ledger", "shard", "pearl",
      "frozen_heart", "trowel", "cape", "loaded_die");

  /** At the start: a charm of its build, else a flash sheet of its build, else the charm. */
  public void chooseKeepsake(RunState run) {
    List<ShopItem> gifts = run.keepsakes();
    ShopItem pick = gifts.isEmpty() ? null : gifts.get(0);
    if (this.strategy != null) {
      for (ShopItem g : gifts) {
        if (g instanceof ShopItem.RuleItem r && this.strategy.charms().contains(r.rule().id())) {
          pick = g;
          break;
        }
        if (g instanceof ShopItem.BookletItem b && this.strategy.sheets().contains(b.pattern())
            && !(pick instanceof ShopItem.RuleItem r2 && this.strategy.charms().contains(r2.rule().id()))) {
          pick = g;
        }
      }
    }
    run.takeKeepsake(pick);
  }

  /** After a boss: the relic highest on its list, unless it holds a better one already. */
  public void chooseRelic(RunState run) {
    HouseRule best = null;
    for (HouseRule r : run.relicChoices()) {
      if (best == null || RELICS.indexOf(r.id()) < RELICS.indexOf(best.id())) {
        best = r;
      }
    }
    if (run.relic() != null && best != null && RELICS.indexOf(run.relic().id()) < RELICS.indexOf(best.id())) {
      best = null;
    }
    run.takeRelic(best);
  }

  /** On the way: the safe choice of each event, or walks past. */
  public void chooseEvent(RunState run) {
    boneyard.core.content.GraveEvent e = run.event();
    if (e == null) {
      return;
    }
    int option = switch (e) {
      case GRAVE_ROBBER, GRAVEDIGGER, VIGIL, DAMP_VAULT -> 0;
      case BONE_DICE, COFFIN -> 1;
      case WISP -> run.rules().size() < 3 ? 0 : 1;
    };
    run.resolveEvent(e.canChoose(option, run) ? option : -1);
  }

  public void shop(Shop shop, RunState run) {
    if (this.strategy != null) {
      this.shopFor(this.strategy, shop, run);
      return;
    }
    boolean bought = true;
    while (bought) {
      bought = false;
      for (ShopItem item : List.copyOf(shop.items())) {
        boolean wanted = switch (item) {
          case ShopItem.RuleItem r -> true;
          case ShopItem.BookletItem b -> true;
          case ShopItem.CellItem c -> true;
          case ShopItem.StoneItem s -> s.stone().inlay() != boneyard.core.model.Inlay.NONE;
          case ShopItem.ToolItem t -> false;
          case ShopItem.EnchantItem e -> false;
        };
        if (wanted && item instanceof ShopItem.RuleItem r && !run.canTakeRule(r.rule())) {
          // full: swap the cheapest charm for a pricier (rarer) one
          HouseRule weakest = run.rules().stream().min(Comparator.comparingInt(HouseRule::price)).orElseThrow();
          if (weakest.price() < r.rule().price() && run.souls() + Shop.sellPrice(weakest) >= item.price()) {
            shop.sellRule(weakest);
          }
        }
        if (wanted && shop.canBuy(item) && shop.buy(item)) {
          bought = true;
        }
      }
    }
    // then enchantments, with souls to spare: only lasting ones (rotten stones crumble, wild needs planning),
    // on the plain stone with the most pips
    for (ShopItem item : List.copyOf(shop.items())) {
      if (item instanceof ShopItem.EnchantItem e && run.souls() >= e.price() + 4
          && e.inlay() != boneyard.core.model.Inlay.ROTTEN && e.inlay() != boneyard.core.model.Inlay.WILD) {
        run.bag().stream().filter(st -> st.inlay() == boneyard.core.model.Inlay.NONE)
            .max(Comparator.comparingInt(Stone::pips)).ifPresent(best -> shop.enchant(e, best));
      }
    }
  }

  // ---- shopping with a plan ----------------------------------------------------------------

  private void shopFor(Strategy plan, Shop shop, RunState run) {
    for (int rerolls = 0; ; rerolls++) {
      this.buyFor(plan, shop, run);
      // leaf on while the souls allow it and keep a few for the next visit, as a player would
      if (rerolls >= 4 || run.souls() < shop.rerollPrice() + 5 || !shop.reroll()) {
        break;
      }
    }
  }

  private void buyFor(Strategy plan, Shop shop, RunState run) {
    if (plan.charms().contains("reliquary")) {
      this.enchantFor(plan, shop, run);     // a stone build: the stones come first
    }
    boolean bought = true;
    while (bought) {
      bought = false;
      for (ShopItem item : List.copyOf(shop.items())) {
        boolean wanted = switch (item) {
          case ShopItem.RuleItem r -> plan.charms().contains(r.rule().id())
              || run.rules().size() <= run.ruleSlots() - 2;    // a filler while slots are free
          case ShopItem.BookletItem b -> plan.sheets().contains(b.pattern()) || run.souls() >= 12;
          case ShopItem.CellItem c -> run.souls() >= 10;
          case ShopItem.StoneItem s -> plan.enchants().contains(s.stone().inlay());
          case ShopItem.ToolItem t -> false;
          case ShopItem.EnchantItem e -> false;
        };
        if (wanted && item instanceof ShopItem.RuleItem r && !run.canTakeRule(r.rule())
            && plan.charms().contains(r.rule().id())) {
          // full: a charm of the build replaces the cheapest one that is not
          run.rules().stream().filter(h -> !plan.charms().contains(h.id()))
              .min(Comparator.comparingInt(HouseRule::price))
              .filter(h -> run.souls() + Shop.sellPrice(h) >= item.price())
              .ifPresent(shop::sellRule);
        }
        if (wanted && shop.canBuy(item) && shop.buy(item)) {
          bought = true;
        }
      }
    }
    this.enchantFor(plan, shop, run);
    // with souls to spare, level the build's patterns at Ossa's, the lowest first: keep a few
    // for the next visit
    for (boolean levelled = true; levelled; ) {
      levelled = false;
      Pattern low = plan.sheets().stream()
          .min(Comparator.comparingInt((Pattern p) -> run.levels().get(p)).thenComparingInt(Pattern::ordinal))
          .orElse(null);
      if (low != null && run.souls() >= shop.levelPrice(low) + 6 && shop.levelUp(low)) {
        levelled = true;
      }
    }
  }

  private void enchantFor(Strategy plan, Shop shop, RunState run) {
    for (ShopItem item : List.copyOf(shop.items())) {
      if (item instanceof ShopItem.EnchantItem e && plan.enchants().contains(e.inlay())
          && run.souls() >= e.price() + 2) {
        run.bag().stream().filter(st -> st.inlay() == boneyard.core.model.Inlay.NONE)
            .max(Comparator.comparingInt(Stone::pips)).ifPresent(best -> shop.enchant(e, best));
      }
    }
  }
}
