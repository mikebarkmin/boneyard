package boneyard.core.model;

/** The four grid directions. y grows downwards, like rows on screen. */
public enum Dir {
  UP(0, -1),
  RIGHT(1, 0),
  DOWN(0, 1),
  LEFT(-1, 0);

  public final int dx;
  public final int dy;

  Dir(int dx, int dy) {
    this.dx = dx;
    this.dy = dy;
  }
}
