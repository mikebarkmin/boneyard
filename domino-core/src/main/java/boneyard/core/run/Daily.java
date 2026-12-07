package boneyard.core.run;

import boneyard.core.content.BagType;
import boneyard.core.content.Stake;
import java.time.LocalDate;
import java.util.Random;
import java.util.Set;

/**
 * The daily dig: one run a day, the same for everyone. The date gives the seed, and the seed the
 * bag and the depth, so players can compare how deep they got. Everything is unlocked in a daily
 * dig, so it is the same run for a new player and an old one.
 */
public final class Daily {

  private Daily() {}

  /** @return the seed of a day's dig */
  public static long seed(LocalDate date) {
    return SeedCode.parse("DAILY " + date);
  }

  /** @return the bag of a day's dig */
  public static BagType bag(LocalDate date) {
    BagType[] bags = BagType.values();
    return bags[new Random(SeedCode.mix(seed(date) ^ 0xBA6L)).nextInt(bags.length)];
  }

  /** @return the depth of a day's dig: from the surface to depth three, by the day */
  public static Stake stake(LocalDate date) {
    return Stake.ofDepth(new Random(SeedCode.mix(seed(date) ^ 0x57A4EL)).nextInt(4));
  }

  /** Starts a day's dig. */
  public static RunState start(LocalDate date) {
    return RunState.start(bag(date), seed(date), stake(date), Set.of());
  }
}
