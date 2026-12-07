# Issue drafts for scratch-for-java

Gaps Boneyard ran into in scratch-for-java 7.2.1, written up to post in the scratch4j tracker. Each one has the use case, what happens now, the workaround and a suggested API.

## 1. Save a screenshot of the stage from code

**Use case.** A debug "tour" that shows every screen of a game and saves a picture of each, to check layouts and text overflow after a change; also pictures for documentation, and a "share my drawing" button in a student project.

**What happens now.** There is no public way to get the drawn frame.

- The internals can already read it back: `Renderer.capture(DrawList)` and `WindowHost`, which `-Dscratch4j.capture` uses.
- But `-Dscratch4j.capture=<folder>` saves only the **first frame** of each stage, into `<folder>/<StageClass>/frame.png`. A screen whose sprites fly in, or which opens a window after a few ticks, is captured too early. Several instances of the same stage class overwrite each other.
- The workaround is an OS tool (`grim`, `screencapture`, …) that grabs the window's rectangle on screen. That is fragile. If the window is on another workspace or covered, it captures **other windows**, possibly private content (it happened to me). It also captures at window size, not stage size.

**Suggested API** (on `Stage`, so it reads like the other blocks):

```java
/** Saves the next drawn frame of this stage as a PNG, at stage size (e.g. 640 x 360). */
public void saveScreenshot(String path);

/** The same; done runs on the game thread once the file is written. */
public void saveScreenshot(String path, Runnable done);
```

- Requested on the game thread, and taken on the window thread from the next draw list. These are the same pixels `Renderer.capture` gives.
- Always at stage resolution, whatever the window size or scale. Missing folders are created.
- It works while the window is minimised, covered or on another workspace, and it never contains other windows.

**Optional, for the existing property:** `-Dscratch4j.capture.after=<ticks>`, plus one file per stage instance (`<StageClass>-1.png`, `-2.png`, …) instead of one `frame.png` per class.

---

## 2. Receive typed characters outside of `ask()`: `whenKeyTyped`

**Use case.** A text field the game draws itself: a player name, a seed or level code, a search box, a chat line. `ask()` is a modal box with its own look, so a game can't use it there.

**What happens now.** The window already receives characters: `InputEvent.Typed` carries a codepoint. But only `Stage.typeIntoAnswer` uses them, while a question from `ask()` is open. Everyone else has to map `KeyCode`s from `whenKeyPressed` to characters, which is wrong in several ways:

- **Keyboard layout.** On a German keyboard, Z and Y are swapped and "-" sits on another key, so the game can't know which key types which character.
- **Shift and AltGr** have to be handled by hand, and upper case, "@" and "€" depend on the layout.
- **Umlauts, accents, dead keys and input methods** (é, ß, ñ, Chinese or Japanese input) can't be typed at all.
- **The numpad** needs extra cases.

**Suggested API** (on `Stage` and `Sprite`, dispatched like `whenKeyPressed`):

```java
/** A character was typed (after layout, Shift, AltGr and dead keys). */
public void whenKeyTyped(String character) {}
```

- It takes a `String`, not an `int` codepoint. That is friendlier for beginners and also holds characters outside the BMP (emoji).
- It is not dispatched while `ask()` is open, because the answer box takes the keys, as now.
- Backspace, Enter, the arrows and the other function keys stay in `whenKeyPressed`; they type nothing.
- Example:

```java
private final StringBuilder name = new StringBuilder();

public void whenKeyTyped(String c) { name.append(c); label.showText(name.toString()); }

public void whenKeyPressed(KeyCode key) {
  if (key == KeyCode.BACKSPACE && name.length() > 0) name.setLength(name.length() - 1);
}
```

---

## 3. Copy and paste text: a clipboard

**Use case.** A game shows a seed or level code with a "Copy" button, and a text field accepts a pasted code (Ctrl+V or a "Paste" button). It is also useful for sharing a score, or a save as text.

**What happens now.** Scratch for Java has no clipboard. The workaround is `java.awt.Toolkit.getDefaultToolkit().getSystemClipboard()`. That pulls AWT into a GLFW program:

- On macOS, AWT and GLFW both want the main thread, and this can hang.
- `java.awt.headless` makes it throw.
- On Wayland it goes through XWayland.

Each call needs a `try/catch`, and it fails silently on some systems.

GLFW has this built in: `glfwSetClipboardString` / `glfwGetClipboardString` (they must run on the main thread).

**Suggested API:**

```java
// Window
public void setClipboard(String text);
/** @return the clipboard's text, "" when it is empty or holds no text */
public String getClipboard();
```

Possibly also on `Stage` (`setClipboard` / `getClipboard`), so students find it next to `ask`/`getAnswer`.

- **`setClipboard`:** called from the game thread and handed to the window thread, fire and forget.
- **`getClipboard`:** asks the window thread and waits for the answer, with a short timeout that returns "".
- **Nice to have:** Ctrl+V (Cmd+V on macOS) pastes into the `ask()` answer box.

---

## 4. Mouse release events, for drag and drop: `whenMouseReleased`

**Use case.** Dragging a card or a tile from a hand onto a board and dropping it there, a slider, or a button that triggers on release.

**What happens now.** `InputEvent.Button` events with `pressed()` dispatch `whenMouseClicked` (on press). Releases are ignored (`Stage.java` around line 1345 in 7.2.1, the `InputEvent.Button b && b.pressed()` branch). So drag and drop has to poll `isMouseDown()` every tick, and keep track itself of which sprite was pressed and where:

- The pointer's position at the release is lost if it moves before the next tick. The drop lands where the pointer is one tick later.
- A press and release between two ticks looks like "never down". That's fine for a click, but the program can't tell it was a release.
- Every program has to write the same small state machine: pressed sprite, press position, "moved far enough to be a drag".

**Suggested API:**

```java
// Stage and Sprite, dispatched to all of them like whenMouseClicked
public void whenMouseReleased(MouseCode button) {}

// Sprite: only the sprite that got whenClicked for this press, even if the pointer has left it
public void whenReleased() {}
```

- `getMouseX()` / `getMouseY()` give the release position during `whenMouseReleased`.
- With `whenReleased`, drag and drop becomes short:

```java
private boolean dragging;

public void whenClicked() { dragging = true; goToFrontLayer(); }
public void run() { if (dragging) setPosition(getMouseX(), getMouseY()); }
public void whenReleased() { dragging = false; dropOn(getMouseX(), getMouseY()); }
```

- **Optional, Scratch-like:** a `setDraggable(true)` on `Sprite`, like Scratch's "set drag mode draggable", that does the above by itself, plus `whenDropped()`.

---

## 5. Measure text before or after drawing it: `getTextWidth` / `getTextHeight`

**Use case.** Layouts that adapt to their text. A heading or score shrinks when it doesn't fit its column. A tooltip or speech box is sized to its text. A label is placed right under a wrapped paragraph. A button grows with a longer translation (German labels are often a third longer than English ones).

**What happens now.** `Text.getWidth()` returns the *wrap width* set with `setWidth`, not how wide the text is drawn. There is no public way to know a text's drawn size or its line count. The renderer knows it exactly: `org.openpatch.scratch.internal.text.TextLayout.of(text, font, size, maxWidth)` gives the lines, `width()` and `height()`, with the pixel grid and fallback glyphs.

The workarounds:

- **Measure with AWT** (`Font.createFont` from the bundled TTF and `getStringBounds`). The widths differ from what is drawn: there's no pixel-grid rounding and no fallback glyphs, so wrapping predicted this way breaks differently from the real text.
- **Call the internal `TextLayout` / `Font.pixelArtFont()` directly.** This matches exactly, which is what my game does now, but it depends on an internal package that may change in any release.

**Suggested API** (on `Text`, plus a static helper for measuring before a `Text` exists):

```java
// Text: the size as drawn now, with its font, size and wrap width
public double getTextWidth();   // the widest line, in stage units
public double getTextHeight();  // all lines
public int getLineCount();

// Text (static): measure without creating a Text, e.g. to choose a size or a box
public static double measureWidth(String text, double size);
public static double measureWidth(String text, double size, double wrapWidth);
public static int countLines(String text, double size, double wrapWidth);
```

- The values come from the same `TextLayout` the renderer uses, so a measured text and a drawn text never disagree.
- For a pixel font, the size is rounded to the pixel grid first, as when drawing.
- With `useFont(...)` set, the static helpers measure in that font.

**Example: a score that shrinks to fit its column:**

```java
score.setTextSize(36);
if (score.getTextWidth() > 90) score.setTextSize(18);
```
