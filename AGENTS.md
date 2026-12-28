# AGENTS.md

Guidance for coding agents working on Boneyard. Read README.md first for the game itself.

## Project layout

The flat layout is also the [Codebude](https://github.com/openpatch/codebude) project format:

- `src/boneyard/core/` — the rules as plain Java, no graphics. Unit-tested in `test/boneyard/core/`.
- `src/boneyard/game/` — the Scratch for Java front end: stages, sprites, HUD, sound.
- `src/boneyard/lang/` — the English and German texts (`.properties`, bundle `boneyard.lang.messages`).
- `assets/` — pictures, sounds, music, shaders, referenced as `assets/…` in the code.
- `test/boneyard/` — unit tests, mirroring the source packages.
- `sim/` — the headless balancing bot, its own Maven project (`mvn -q -f sim/pom.xml exec:java`
  after `mvn install` at the root). Not part of the release zip.
- `tools/release.sh` — packs `src/boneyard/` + `assets/` into `dist/boneyard-codebude-<version>.zip`,
  importable into Codebude at https://codebude.openpatch.org/.
- `tools/verify-codebude.mjs` — imports the zip into a headless local Codebude (chromium), runs the
  game and checks the JSON save round trip. Needs Codebude's `pnpm build` output.

## Codebude compatibility

The game also runs in Codebude's browser runtime (Jaja: Java compiled to JavaScript). The
desktop APIs that do not exist there are worked around in the code, and new code must too:

- **No static `Window.useFullScreen()`** — use `window.setFullScreen(true)` after creating the
  window (in `Main`).
- **No Java serialization** — saves are JSON via scratch4j's `SaveData` (public-field data
  classes). The run checkpoint (`RunSave`) uses snapshot DTOs (`Saved` classes with `save()` /
  `restore()`) and shares references through `Restore`/`StoneCache`/`SaveIds`, so a stone in the
  bag and on the grid stays one object. `LocalDate.parse` does not exist there either (see
  `RunSave.parseDate`).
- **No `ResourceBundle.Control`** — `I18n.load` asks for `Locale.ROOT` to get the base (English)
  bundle without falling back to the system locale.
- **No `Thread.join()`** — threads run by taking turns. Write files synchronously instead of on a
  background thread.

Also: `SaveData` saves to the project's `saves/` folder in Codebude (desktop: the user's data
folder); the AWT clipboard (`Clipboard.java`) works through Scratch's copy/paste handlers;
`tools/verify-codebude.mjs` prints "Codebude does not have these parts of Java yet" warnings for
JDK members the runtime lacks — a release should produce none.

## The library

The game is built on Scratch for Java, maintained by the same person, checked out at
`~/Sources/openpatch/scratch-for-java`. When the game hits a limit of the library, improve the
library (follow its own AGENTS.md: reference example, Javadoc tags, changeset, tests) rather than
working around it here. Then run `tools/use-local-scratch.sh` to use the change. Never
`mvn install` the library itself: the script installs its fat jar under the separate coordinates
`local.scratch4j:scratch-all:dev`.

## Rules of thumb

- Rules belong in `src/boneyard/core/` with a test in `test/boneyard/core/`; the game only shows them.
- The core never knows about the screen; the scoring engine returns steps, the game animates them.
- Format numbers with `Locale.ROOT` (the machine's locale is German).
- Keep the Codebude compatibility constraints in mind (see above): no static `useFullScreen`, no
  Java serialization, no `Thread.join`, no `ResourceBundle.Control`, no `LocalDate.parse`.
- After changing save data classes, run `mvn test` (RunSaveTest round-trips the JSON) and
  `tools/release.sh && node tools/verify-codebude.mjs` (the same round trip in the browser).
