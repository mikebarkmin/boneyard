package boneyard.core.content;

import boneyard.core.model.Grid;

/**
 * Hand-made grid templates. Each string is one row: {@code .} normal, {@code #} wall,
 * {@code +} bonus, {@code x} curse, {@code -} minus, {@code d} doubles only, {@code ?} dice,
 * {@code $} gold, {@code 2} double pip, {@code c} cracked.
 */
public final class Layouts {

  // A small board on purpose: a table places at most 12 stones (24 cells), so by its end half the
  // board is full and every placement counts: dead ends, boxed-in lines, the last free spot.
  public static final int WIDTH = 8;
  public static final int HEIGHT = 6;

  public static final String[] OPEN = {
      "........",
      "........",
      "........",
      "........",
      "........",
      "........"};

  public static final String[] PILLARS = {
      "........",
      "..#..#..",
      "........",
      "........",
      "..#..#..",
      "........"};

  public static final String[] CORRIDORS = {
      "........",
      ".######.",
      "........",
      "###..###",
      "........",
      "........"};

  public static final String[] DIAMOND = {
      "##....##",
      "#......#",
      "........",
      "........",
      "#......#",
      "##....##"};

  // ---- the grounds of ordinary plots: each plot of a crypt picks one ------------------------

  public static final String[] CROSSING = {
      "...##...",
      "........",
      "#......#",
      "#......#",
      "........",
      "...##..."};

  public static final String[] TOMB = {
      "........",
      "........",
      "...##...",
      "...##...",
      "........",
      "........"};

  public static final String[] SLOPE = {
      "......##",
      ".......#",
      "........",
      "........",
      "#.......",
      "##......"};

  public static final String[] CANDLES = {
      "........",
      ".+....+.",
      "........",
      "........",
      ".+....+.",
      "........"};

  public static final String[] CHAPEL = {
      "#......#",
      "........",
      "..+..+..",
      "........",
      "........",
      "#......#"};

  public static final String[] TREASURY = {
      "$......$",
      "........",
      "...##...",
      "........",
      "........",
      "$......$"};

  public static final String[] GAMBLERS_ROW = {
      "........",
      "........",
      "..?..?..",
      "........",
      "........",
      "........"};

  public static final String[] FENCES = {
      "........",
      "###.....",
      "........",
      "........",
      ".....###",
      "........"};

  public static final String[] OSSUARY = {
      "........",
      "...2....",
      ".#....#.",
      "........",
      "....2...",
      "........"};

  public static final String[] CORNER = {
      "###.....",
      "##......",
      "#.......",
      "........",
      "........",
      "........"};

  /** The grounds an ordinary plot can have: the open field twice as often as any other. */
  public static final java.util.List<String[]> ORDINARY = java.util.List.of(OPEN, OPEN, DIAMOND, CROSSING, TOMB,
      SLOPE, CANDLES, CHAPEL, TREASURY, GAMBLERS_ROW, FENCES, OSSUARY, CORNER);

  private Layouts() {}

  public static Grid build(String[] template) {
    return Grid.fromTemplate(template);
  }

  /** Copies the walls of a template onto an existing grid. */
  public static void overlayWalls(Grid grid, String[] template) {
    for (int y = 0; y < grid.height() && y < template.length; y++) {
      for (int x = 0; x < grid.width() && x < template[y].length(); x++) {
        if (template[y].charAt(x) == '#') {
          grid.cell(x, y).setType(boneyard.core.model.CellType.WALL);
        }
      }
    }
  }
}
