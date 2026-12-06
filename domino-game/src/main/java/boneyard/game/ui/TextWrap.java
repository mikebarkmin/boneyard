package boneyard.game.ui;

import boneyard.game.Style;
import org.openpatch.scratch.internal.text.Font;
import org.openpatch.scratch.internal.text.TextLayout;

/** Measures Jersey 10 with the same pixel grid, wrapping and fallback glyphs as the renderer. */
public final class TextWrap {

  private TextWrap() {}

  public static TextLayout layout(String text, double size, double maxWidth) {
    Font font = Font.pixelArtFont();
    return TextLayout.of(text, font, font.roundToPixelGrid(size), maxWidth);
  }

  /** The width of a line at the standard text size, in stage pixels. */
  public static double width(String line) {
    return layout(line, Style.TEXT, 0).width();
  }
}
