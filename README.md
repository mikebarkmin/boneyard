# Boneyard

A roguelike about dominoes: place stones on a grid, build patterns (Fives, Bergen, Lock, Chain,
Spinner, …), multiply them with house rules and reach the score line. Eight crypts, a visit to the
bone artist after every table (she enchants the stones you choose), and ten bosses that twist the rules or reshape the grid.
The score lines grow like Balatro's, so the runs are won by multiplying; after the Boneyard King the
dig goes on in endless mode.

Every run goes a little differently: eight bags, charms that merge into higher tiers when you buy them twice, a keepsake to start the build, twelve grounds and
twelve twists for the plots, events on the way, a relic from every boss, and charms, bosses and bags
that unlock through achievements. Winning opens the next of eight depths for that bag, and the
daily dig is the same run for everyone. The collection keeps what you found and your last runs.

Boneyard is also a **reference implementation for [scratch-for-java](https://github.com/openpatch/scratch-for-java)**:
the code is written to be read and learned from.

## Build and run

Needs Java 21 and Maven.

    mvn -q -pl domino-game -am install    # build the game and install its matching core
    mvn -q -pl domino-game exec:java       # start the game

Run the build command again after changing the core. You can also launch the standalone
build with `java -jar domino-game/target/boneyard.jar`.

Options (after `-Dexec.args=`): `--debug` (F1: +20 souls, F2: end the table now, F3: win the table now; F12 then G on the title
screen: shader gallery), `--tour` (shows every screen in turn; `mvn … -Dtour.from=21` starts at a later step).

Balance simulation with a bot that plays whole runs:

    mvn -q -pl domino-sim exec:java -Dexec.args="300 BONE 10"   # runs, bag, beam width
    mvn -q -pl domino-sim exec:java -Dexec.args="200 BONE 6 all"  # every build with every bag
    mvn -q -pl domino-sim exec:java -Dexec.args="200 BONE 6 all 4"  # the same, four depths down

## Modules

| Module | What |
|---|---|
| `domino-core` | The game rules as plain Java, no graphics: grid, legal moves, patterns, scoring, house rules, bosses, shop, runs. Unit-tested. |
| `domino-game` | The scratch-for-java front end: stages (screens), sprites, shaders, sounds, texts in English and German. |
| `domino-sim` | A headless bot (beam search over previews) for balancing. |

The core never knows about the screen. The scoring engine returns a list of steps; the game
only replays them as an animation (`ScoreAnimator`). That split is the main idea worth copying.

## Art

Pixel art on a 640 × 360 stage. To change or add pictures see **[ART.md](ART.md)**: open a PNG in
`domino-game/src/main/resources/assets/`, draw, save, run.

## Documents

- [PLAN.md](PLAN.md): the design (rules, content, bosses, shop, architecture, milestones)
- [ART.md](ART.md): sizes, names and palette for every picture
- [CREDITS.md](CREDITS.md)
