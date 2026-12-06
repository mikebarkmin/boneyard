package boneyard.game.ui;

import boneyard.game.Style;
import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Breaks text into lines for the pixel font, measuring with its real glyph widths. Knowing the
 * exact number of lines lets a tooltip place things precisely. Scratch for Java ships the font
 * (Jersey 10) at the root of its jar.
 */
public final class TextWrap {

  private static final FontRenderContext CONTEXT = new FontRenderContext(null, false, true);
  private static Font font;

  private TextWrap() {}

  private static Font font() {
    if (font == null) {
      try (InputStream in = TextWrap.class.getClassLoader().getResourceAsStream("Jersey10-Regular.ttf")) {
        font = Font.createFont(Font.TRUETYPE_FONT, in).deriveFont((float) Style.TEXT);
      } catch (Exception e) {
        font = new Font(Font.MONOSPACED, Font.PLAIN, 10);
      }
    }
    return font;
  }

  /** @return the width of a line at {@link Style#TEXT}, in stage pixels */
  public static double width(String line) {
    return font().getStringBounds(line, CONTEXT).getWidth();
  }

  /** @return the text broken into lines no wider than maxWidth (paragraphs kept) */
  public static List<String> lines(String text, double maxWidth) {
    List<String> lines = new ArrayList<>();
    for (String paragraph : text.split("\n", -1)) {
      StringBuilder line = new StringBuilder();
      for (String word : paragraph.split(" ")) {
        String candidate = line.isEmpty() ? word : line + " " + word;
        if (width(candidate) <= maxWidth || line.isEmpty()) {
          line.setLength(0);
          line.append(candidate);
        } else {
          lines.add(line.toString());
          line.setLength(0);
          line.append(word);
        }
      }
      lines.add(line.toString());
    }
    return lines;
  }
}
