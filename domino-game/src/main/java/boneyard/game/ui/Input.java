package boneyard.game.ui;

import org.openpatch.scratch.MouseCode;

/**
 * Remembers which mouse button was pressed last. Scratch's {@code whenClicked} does not say which
 * button it was, so every stage records it in {@code whenMouseClicked}, which runs first.
 */
public final class Input {

  private static MouseCode lastButton = MouseCode.LEFT;

  private Input() {}

  public static void pressed(MouseCode button) {
    lastButton = button;
  }

  public static boolean isLeft() {
    return lastButton == MouseCode.LEFT;
  }

  public static boolean isRight() {
    return lastButton == MouseCode.RIGHT;
  }
}
