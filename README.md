# Boneyard

<p align="center">
  <img src="art/steam/store/main-capsule.jpg" alt="Boneyard cover art: the gold wordmark and the Boneyard King, a skeletal monarch with a crown of ivory dominoes, over a dark crypt" width="800">
</p>

A roguelite about dominoes: place stones on a grid, build patterns (Fives, Bergen, Lock, Chain,
Spinner, …), multiply them with house rules and reach the score line. Eight crypts, a visit to the
bone artist after every table (she enchants the stones you choose), and ten bosses that twist the rules or reshape the grid.
The score lines grow like Balatro's, so the runs are won by multiplying; after the Boneyard King the
dig goes on in endless mode.

Every run goes a little differently: eight bags, charms that merge into higher tiers when you buy them twice, a keepsake to start the build, twelve grounds and
twelve twists for the plots, events on the way, a relic from every boss, and charms, bosses and bags
that unlock through achievements. Winning opens the next of eight depths for that bag, and the
daily dig is the same run for everyone. The collection keeps what you found and your last runs.

Boneyard is also a **reference implementation for [scratch-for-java](https://github.com/openpatch/scratch-for-java)**:
the code is written to be read and learned from. See the [Scratch for Java demo guide](docs/scratch4j-issues.md)
for examples to study, workarounds in 7.2.1 and proposed API changes.

## Build and run

Needs Java 21, Maven, and a checkout of Scratch for Java (the game builds against the library's
current state, like [painter](../painter) does).

    tools/use-local-scratch.sh                # build the library, install it as local.scratch4j:scratch-all:dev
    mvn -q install                            # build and test the game
    mvn -q exec:java                          # play

`SCRATCH4J_DIR` points the first script at another checkout (default
`~/Sources/openpatch/scratch-for-java`). You can also launch the standalone
build with `java -jar target/boneyard.jar`.

Options (after `-Dexec.args=`): `--debug` (F1: +20 souls, F2: end the table now, F3: win the table now; F12 then G on the title
screen: shader gallery), `--tour` (shows every screen in turn; `mvn … -Dtour.from=21` starts at a later step).

Balance simulation with a bot that plays whole runs (built separately, after `mvn install`):

    mvn -q -f sim/pom.xml exec:java -Dexec.args="300 BONE 10"   # runs, bag, beam width
    mvn -q -f sim/pom.xml exec:java -Dexec.args="200 BONE 6 all"  # every build with every bag
    mvn -q -f sim/pom.xml exec:java -Dexec.args="200 BONE 6 all 4"  # the same, four depths down

## Codebude release

The repository layout **is** the [Codebude](https://github.com/openpatch/codebude) project
format: sources in `src/boneyard/`, assets in `assets/`. To pack a release zip that Codebude
imports directly:

    tools/release.sh               # builds dist/boneyard-codebude-<version>.zip

Then import the zip at [codebude.openpatch.org](https://codebude.openpatch.org/) (New project →
Java → drop the zip into the file tree). The entry point is `boneyard.game.Main`.
`tools/verify-codebude.mjs` checks a release headlessly: it imports the zip into a local
Codebude (chromium), runs the game and exercises the JSON save round trip.

Three things differ from the desktop version in Codebude's browser runtime, and the code works
around them: full screen uses `window.setFullScreen(true)` (the static `Window.useFullScreen()`
does nothing there), saves are JSON (`SaveData`) instead of Java serialization, and the language
bundle asks for `Locale.ROOT` for English (no `ResourceBundle.Control` to prevent fallback).

## Layout

| Path | What |
|---|---|
| `src/boneyard/core/` | The game rules as plain Java, no graphics: grid, legal moves, patterns, scoring, house rules, bosses, shop, runs. Unit-tested in `test/boneyard/core/`. |
| `src/boneyard/game/` | The scratch-for-java front end: stages (screens), sprites, shaders, sounds. |
| `src/boneyard/lang/` | The English and German texts (`.properties`). |
| `assets/` | Pictures, sounds, music and shaders, referenced as `assets/…` in the code. |
| `sim/` | A headless bot (beam search over previews) for balancing; its own Maven project, not part of the release zip. |
| `tools/` | Asset generators, `use-local-scratch.sh`, `release.sh`, `verify-codebude.mjs`. |

The core never knows about the screen. The scoring engine returns a list of steps; the game
only replays them as an animation (`ScoreAnimator`). That split is the main idea worth copying.
Saves (settings, profile, the run in progress) are JSON via scratch4j's `SaveData`: on the
desktop in the user's data folder, in Codebude in the project's `saves/` folder.

## Art

Pixel art on a 640 × 360 stage. To change or add pictures see **[ART.md](ART.md)**: open a PNG in
`assets/`, draw, save, run.

## Documents

- [PLAN.md](PLAN.md): the design (rules, content, bosses, shop, architecture, milestones)
- [ART.md](ART.md): sizes, names and palette for every picture
- [CREDITS.md](CREDITS.md)

## License

Boneyard is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, either version 3 of
the License, or (at your option) any later version. See [LICENSE](LICENSE) for the full text.

Copyright (C) 2026 Mike Barkmin

SPDX-License-Identifier: GPL-3.0-or-later
