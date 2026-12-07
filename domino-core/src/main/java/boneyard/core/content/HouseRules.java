package boneyard.core.content;

import boneyard.core.content.rules.AllThrees;
import boneyard.core.content.rules.BareBones;
import boneyard.core.content.rules.BlankSigil;
import boneyard.core.content.rules.BoneyardRat;
import boneyard.core.content.rules.Clockwork;
import boneyard.core.content.rules.CornerStone;
import boneyard.core.content.rules.Crossroads;
import boneyard.core.content.rules.DominoEffect;
import boneyard.core.content.rules.DoubleTrouble;
import boneyard.core.content.rules.EdgeRunner;
import boneyard.core.content.rules.EvenKeel;
import boneyard.core.content.rules.ForkedPath;
import boneyard.core.content.rules.FuneralProcession;
import boneyard.core.content.rules.GraveChoir;
import boneyard.core.content.rules.GraveSifter;
import boneyard.core.content.rules.HeavyHand;
import boneyard.core.content.rules.HighRoller;
import boneyard.core.content.rules.HungryGrave;
import boneyard.core.content.rules.LastCall;
import boneyard.core.content.rules.LongArm;
import boneyard.core.content.rules.LuckySeven;
import boneyard.core.content.rules.MatadorCode;
import boneyard.core.content.rules.Mourners;
import boneyard.core.content.rules.MourningBell;
import boneyard.core.content.rules.Muggins;
import boneyard.core.content.rules.OddFellow;
import boneyard.core.content.rules.PaupersGrave;
import boneyard.core.content.rules.Ossuary;
import boneyard.core.content.rules.Purifier;
import boneyard.core.content.rules.Reliquary;
import boneyard.core.content.rules.SeventhSeal;
import boneyard.core.content.rules.SnakeEyes;
import boneyard.core.content.rules.Sniff;
import boneyard.core.content.rules.Surveyor;
import boneyard.core.content.rules.TallyMarks;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The list of all house rules. To add a rule: write a class in {@code content.rules}, add it here
 * and add its name and description to the message files.
 */
public final class HouseRules {

  private static final List<Supplier<HouseRule>> ALL = List.of(
      MatadorCode::new, Muggins::new, Sniff::new, LongArm::new, Clockwork::new,
      BoneyardRat::new, SnakeEyes::new, Surveyor::new, Purifier::new, EdgeRunner::new,
      HighRoller::new, EvenKeel::new, OddFellow::new, DominoEffect::new, CornerStone::new,
      DoubleTrouble::new, AllThrees::new, HeavyHand::new, LastCall::new, LuckySeven::new,
      // charms that grow during a run
      Ossuary::new, TallyMarks::new, GraveChoir::new, HungryGrave::new,
      // one per build: Bergen, Chain, Matador, enchanted stones
      Mourners::new, FuneralProcession::new, SeventhSeal::new, Reliquary::new,
      // for the starters: Spinner (Ghost), small hands (Ebony, Ghost), plain stones (Bone)
      Crossroads::new, PaupersGrave::new, BareBones::new,
      ForkedPath::new, MourningBell::new, GraveSifter::new, BlankSigil::new);

  private HouseRules() {}

  /** @return a fresh instance of every rule */
  public static List<HouseRule> all() {
    List<HouseRule> result = new ArrayList<>();
    for (Supplier<HouseRule> s : ALL) {
      result.add(s.get());
    }
    return result;
  }

  public static HouseRule create(String id) {
    for (Supplier<HouseRule> s : ALL) {
      HouseRule rule = s.get();
      if (rule.id().equals(id)) {
        return rule;
      }
    }
    throw new IllegalArgumentException("No house rule " + id);
  }

  /**
   * Picks a random rule, weighted by rarity, that is not in {@code exclude}.
   *
   * @return the rule, or null if every rule is excluded
   */
  public static HouseRule random(Random random, Set<String> exclude) {
    return random(random, exclude, Set.of(), Set.of());
  }

  /**
   * Picks a random rule, weighted by rarity, that is not in {@code exclude}; a rule in
   * {@code favoured} (the build the player has begun, see {@link Builds}) weighs twice as much, and
   * so does one in {@code owned}: a second copy is what merges a charm to the next tier.
   *
   * @return the rule, or null if every rule is excluded
   */
  public static HouseRule random(Random random, Set<String> exclude, Set<String> favoured, Set<String> owned) {
    List<HouseRule> pool = new ArrayList<>();
    int total = 0;
    for (HouseRule r : all()) {
      if (!exclude.contains(r.id())) {
        pool.add(r);
        total += weight(r, favoured, owned);
      }
    }
    if (pool.isEmpty()) {
      return null;
    }
    int roll = random.nextInt(total);
    for (HouseRule r : pool) {
      roll -= weight(r, favoured, owned);
      if (roll < 0) {
        return r;
      }
    }
    return pool.get(pool.size() - 1);
  }

  private static int weight(HouseRule rule, Set<String> favoured, Set<String> owned) {
    return rule.rarity().weight * (favoured.contains(rule.id()) ? 3 : owned.contains(rule.id()) ? 2 : 1);
  }
}
