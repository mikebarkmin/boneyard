package boneyard.game;

import org.openpatch.scratch.Color;

/** The colours of "a domino hall at night", and a few layout constants. */
public final class Style {

  public static final Color BONE = new Color(241, 233, 214);
  public static final Color BRASS = new Color(217, 164, 65);
  public static final Color BRASS_LIGHT = new Color(255, 226, 140);
  public static final Color CRIMSON = new Color(179, 38, 58);
  public static final Color INK = new Color(20, 26, 42);
  public static final Color FELT = new Color(15, 59, 51);
  public static final Color POINTS = new Color(90, 170, 255);
  public static final Color MULT = new Color(255, 96, 110);
  /** Souls, the currency: a pale will-o'-the-wisp green. */
  public static final Color SOULS = new Color(143, 209, 158);
  public static final Color MUTED = new Color(170, 178, 196);
  public static final Color GOOD = new Color(120, 220, 160);
  public static final Color BAD = new Color(255, 110, 110);
  /** The colours of a charm's tiers, I to IV. */
  private static final Color[] TIERS = {new Color(241, 233, 214), new Color(110, 190, 255), new Color(200, 140, 255),
      new Color(255, 120, 110)};

  /** @return the colour of a charm tier (1 to 4) */
  public static Color tier(int tier) {
    return TIERS[Math.max(0, Math.min(TIERS.length - 1, tier - 1))];
  }

  /**
   * The stage is 640 x 360 pixel-art pixels; (0, 0) is its centre and y grows upwards. The window
   * scales it by whole numbers: 2x on a Steam Deck, 3x at 1080p, 4x at 1440p.
   */
  public static final int WIDTH = 640;
  public static final int HEIGHT = 360;

  /**
   * Text sizes. The pixel font (Jersey 10, built into Scratch for Java) has its pixels on a grid
   * of 18.67 units, so text comes in whole multiples: small, big and huge.
   */
  public static final double TEXT = 18.67;
  public static final double TEXT_BIG = 37.34;
  public static final double TEXT_HUGE = 56;

  private Style() {}

  /** @return "12,345"; from a hundred million on "1.23e8", so endless scores still fit */
  public static String number(long value) {
    if (Math.abs(value) >= 100_000_000L) {
      return scientific(value, 2);
    }
    return String.format(java.util.Locale.ROOT, "%,d", value);
  }

  /** Shortens large point counts to fit the score chip. */
  public static String chipPoints(long value) {
    return value >= 100_000 ? chipScientific(value) : number(value);
  }

  private static String chipScientific(double value) {
    return scientific(value, Math.abs(value) >= 1_000_000_000 ? 1 : 2);
  }

  private static String scientific(double value, int decimals) {
    int exp = (int) Math.floor(Math.log10(Math.abs(value)));
    double mantissa = value / Math.pow(10, exp);
    if (Math.abs(mantissa) >= 9.995) {
      mantissa /= 10;
      exp++;
    }
    return String.format(java.util.Locale.ROOT, "%." + decimals + "fe%d", mantissa, exp);
  }

  /** @return "x1.5" or "x2" */
  public static String factor(double value) {
    if (value == Math.rint(value)) {
      return "x" + (long) value;
    }
    // x1.25 stays x1.25, x1.50 becomes x1.5
    return "x" + String.format(java.util.Locale.ROOT, "%.2f", value).replaceAll("0+$", "");
  }

  /** @return a Mult value with at most one decimal */
  public static String mult(double value) {
    if (Math.abs(value) >= 100_000) {
      return chipScientific(value);
    }
    return value == Math.rint(value) ? Long.toString((long) value) : String.format(java.util.Locale.ROOT, "%.1f", value);
  }
}
