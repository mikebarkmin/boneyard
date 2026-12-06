package boneyard.core.model;

/**
 * A stone half on the grid that new stones can attach to.
 *
 * @param pos the cell of the half
 * @param value the number it shows
 * @param owner the stone it belongs to
 * @param fromDouble whether that stone is a double (needed for the Double Bergen pattern)
 */
public record OpenEnd(Pos pos, int value, PlacedStone owner, boolean fromDouble) {}
