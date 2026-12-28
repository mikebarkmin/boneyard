package boneyard.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import boneyard.core.content.BagType;
import boneyard.core.run.RunState;
import boneyard.core.run.SeedCode;
import boneyard.core.run.Shop;
import boneyard.core.run.TableState;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeedTest {

  @Test
  void aCodeReadsBackAsItsSeed() {
    for (long seed : new long[] {0, 1, -1, Long.MAX_VALUE, Long.MIN_VALUE, 0x1234_5678_9abc_def0L}) {
      String code = SeedCode.format(seed);
      assertEquals(15, code.length());
      assertEquals(seed, SeedCode.parse(code));
      assertEquals(seed, SeedCode.parse(code.toLowerCase().replace("-", " ")));
    }
  }

  @Test
  void anyTextIsASeed() {
    assertEquals(SeedCode.parse("Boneyard"), SeedCode.parse("BONEYARD"));
    assertNotEquals(SeedCode.parse("BONEYARD"), SeedCode.parse("BONEYARDS"));
  }

  @Test
  void theSameSeedGivesTheSameRun() {
    long seed = SeedCode.parse("K7Q2-MX4B-9TZ3H");
    assertEquals(fingerprint(seed), fingerprint(seed));
    assertNotEquals(fingerprint(seed), fingerprint(seed + 1));
  }

  @Test
  void shopsAndOffersDoNotDependOnHowOftenTheyWereAskedFor() {
    RunState a = RunState.start(BagType.BONE, 99);
    RunState b = RunState.start(BagType.BONE, 99);
    for (int i = 0; i < 5; i++) {
      b.currentBoss();
      b.openShop();
    }
    assertEquals(a.offers().toString(), b.offers().toString());
    assertEquals(a.openShop().items().toString(), b.openShop().items().toString());
  }

  /** The first plot's offers, hand and the shop after it. */
  private static String fingerprint(long seed) {
    RunState run = RunState.start(BagType.BONE, seed);
    String offers = run.offers().toString();
    TableState table = run.startTable(run.offers().get(0));
    List<?> hand = List.copyOf(table.hand());
    Shop shop = run.openShop();
    return offers + hand + shop.items() + run.bosses();
  }
}
