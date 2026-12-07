# Boneyard art guide

Boneyard is pixel art on a **640 × 360** stage. The window scales it by whole numbers only
(2× on a Steam Deck, 3× at 1080p, 4× at 1440p), so every picture is drawn at its real size and
every pixel stays a sharp square. Scratch for Java does this for us: `Window.usePixelArt()` in
`Main.java`.

## Adding or changing a picture

1. Open the PNG in `domino-game/src/main/resources/assets/` with a pixel editor
   (Aseprite, LibreSprite, Pixelorama, GIMP with the pencil tool).
2. Draw, save as PNG with transparency.
3. Start the game. That's it. No build step for single pictures.

`tools/build_assets.py` only creates files that are **missing**, so it never overwrites your
work (unless you pass `--force`).

A rule, tool or boss **without** a picture shows `ui/unknown.png` (a "?"), so new content can be
played before it has art. To give it art, add a file named after its id.

## Palette

Use `art/pixel/palette.gpl` (33 colours). Load it in Aseprite with *Palette → Load palette*, in
GIMP with *Palettes → Import*. `palette.png` shows the colours, `palette.hex` lists them.

| Use              | Colours                                   |
|------------------|-------------------------------------------|
| outlines, shadow | `#14101e` `#261c33` `#3b2d48`             |
| felt             | `#0e2a2a` `#13403a` `#1d5a4c` `#2a7a5f`   |
| bone / ivory     | `#7e6a4b` … `#fff6e0`                     |
| brass / gold     | `#5e3414` … `#ffe08a`                     |
| Mult (red)       | `#4f1030` `#8f1d3a` `#d6334a` `#ff6b6b`   |
| points (blue)    | `#1c2a5c` `#2c4f9e` `#4a90d9` `#8fd3ff`   |

Style: a 1 px dark outline (`#14101e`) around objects, light from the top left, 2–3 shades per
material, no anti-aliasing, no soft gradients.

## Sizes and names

| Folder (under `assets/`)   | Size      | Name                         | Notes |
|----------------------------|-----------|------------------------------|-------|
| `rules/`                   | 32 × 32   | `<rule id>.png`              | ids are in `HouseRules.java`, e.g. `snake_eyes`; the boss relics too (`content/relics/Relics.java`, e.g. `trowel`) |
| `tools/`                   | 32 × 32   | `<tool id>.png`              | `chisel`, `saw`, `chalk`, … |
| `bosses/`                  | 64 × 64   | `<boss id>.png`              | `mason`, `frost`, `king`, … |
| `npc/`                     | 64 × 64   | `<id>.png`                   | portraits of characters who talk to you: `bone_artist`; from `art/pixel/src/npc` via `build_assets.py npc` |
| `events/`                  | 64 × 64   | `<event id>.png`             | round night scenes of the events on the way: `grave_robber`, `damp_vault`, `gravedigger`, `bone_dice`, `vigil`, `wisp`, `coffin` |
| `badges/`                  | 32 × 32   | `<id>.png`                   | small menu pictures: `depth` (the spade on the bag screen), `daily`, `collection` |
| `cells/`                   | 20 × 20   | `<cell type>.png`            | objects lying on the ground: `bonus` (a candle), `gold`, `curse`, …, plus `fog`, `end`, `candidate`; mostly transparent |
| `boards/<style>/`          | see below |                              | the place of a table |
| `cells/restrict_*.png`     | 20 × 20   | `restrict_<kind>.png`        | a badge drawn over a cell, mostly transparent |
| `stones/<theme>/`          | 20 × 40   | `<low>_<high>.png`, `back.png` | generated, see below |
| `ui/`                      | various   |                              | see below |

Keep pictures at **even** sizes: a picture is centred on its position, and an odd size would put
its pixels between screen pixels.

On a table the board and the stones (on the board and in the hand) are shown at **double size**
(`TableStage.CELL = 40`, `HandView.SCALE = 2`): the same 20 × 20 and 20 × 40 pictures, every art
pixel a 2 × 2 block. Draw them at their real size as always; elsewhere (shop, bag) they stay 1×.

### Stones

There are 55 stones per theme (0|0 to 9|9), so they are composed from two templates per theme in
`art/pixel/templates/`:

- `stone_<theme>.png` (20 × 40): the blank stone, with the line in the middle.
- `faces_<theme>.png` (200 × 20): ten 20 × 20 faces side by side, the pips for 0 to 9.

Edit a template, then run

    python3 tools/build_assets.py stones --force

The themes match the starting bags, each a set carved from its own material: `bone` (ivory
bone, ebony pips), `ebony` (black ebony, bone pips), `gilded` (yellowed bone, gold-leaf corners),
`marrow` (bone stained red), `ghost` (pale blue spectral bone), `charnel` (old grey-brown bone, the
double-nine), `jet` (polished black jet with silver pips) and `ash` (ash-grey bone). Every stone has the same few
pixels of grain, and every back shows a skull over crossed bones. A new theme needs a line in
`THEMES` in `build_assets.py` and a bag in `BagType.java`.
Inlays (gold, rotten, …) are not pictures: the stone shader (`shaders/stone.frag`) paints them.

### Boards: where a table is played

Ordinary tables are played in a graveyard (`yard`). Every boss brings its own place: a folder
named after the boss (`mason`, `accountant`, `matador`, `purist`, `frost`, `hoarder`, `mirror`,
`gambler`, `collapse`, `king`), and the shop is the bone artist's studio (`studio`, only a
scene). Each folder holds

| File                       | Size      | What |
|----------------------------|-----------|------|
| `ground_0.png` … `ground_3.png` | 20 × 20 | the ground of a free cell; the game mixes the four so the board does not look tiled. Keep a darker line on the right and bottom edge: that is how the grid reads. |
| `wall.png`                 | 20 × 20   | what stands on a wall cell (a tombstone, a stack of ledgers, a block of ice …), transparent around it |
| `frame.png`                | 16 × 16   | the fence around the board, nine-slice with a 4 px border; the middle is transparent |
| `bg.png`                   | 320 × 180 | the scene behind everything, shown at 2×. Keep the middle calm: the board covers it. |

A file a folder does not have is taken from `yard`, so a new place can start with a single
picture. The weather (mist, snow, embers, dust, glints …) and the colour of the light are not
pictures: the room shader draws them (`shaders/room.frag`), and `view/BoardStyle.java` says which
place gets which. The scenes were painted by Codex (`art/pixel/CODEX_BOARDS_BRIEF.md`) and snapped
to the palette from `art/pixel/src/bg/`; the tiles, walls and frames are drawn by
`build_assets.py boards`.

### UI

| File                          | Size     | Notes |
|-------------------------------|----------|-------|
| `panel`                    | 20 × 20   | the big brass-rimmed panel with riveted corner plates; nine-slice, 6 px border |
| `panel_dark`, `card`, `card_hover` | 16 × 16 | nine-slice: the 4 px border is kept, the middle stretches |
| `button`, `button_green`, `button_blue` (+ `_hover`, `_pressed`), `button_disabled` | 16 × 16 | carved tablets with a lip below and a brass stud in each corner; nine-slice, 4 px border (5 px at the bottom). `_pressed` has sunk onto its lip |
| `shade`                    | 12 × 12   | a see-through ink strip behind text on a busy scene, alpha in hard steps; nine-slice, 4 px border |
| `chip_points`, `chip_mult`, `chip_souls`, `chip_score` | 12 × 12 | nine-slice, 4 px border |
| `soul`                        | 10 × 12  | the currency; drawn after every amount of souls |
| `slot`, `select`              | 36 × 36  | empty icon slot, hover frame |
| `unknown`                     | 32 × 32  | stands in for missing icons |
| `logo`                        | any      | the title; made from the pixel font by `build_assets.py logo` |
| `fire_canvas`                 | 112 × 72 | empty: the soul fire shader paints flames on it |
| `spark`, `white`, `screen`    | tiny     | tinted or stretched by the game |

## Fonts

The game uses the pixel font **Jersey 10** that comes with Scratch for Java. Text sizes are whole
multiples of its pixel: `Style.TEXT` (10 px capitals), `Style.TEXT_BIG`, `Style.TEXT_HUGE`. It
covers German umlauts and ß; it has no arrows (→).

## Sounds

The scoring sounds (`assets/sfx/*.ogg`) are synthesized by `tools/build_sfx.py` (needs numpy,
scipy and ffmpeg). They are tuned to one scale, so change the scale or the instruments there and
run it again; everything else is Kenney's sounds inside Scratch for Java.

## Music

The looping tracks in `assets/music/*.ogg` are composed and synthesized by
`tools/build_music.py`. Each boss uses `boss_<id>.ogg` on its plot and relic screen, with
`boss.ogg` as a fallback. Run `python3 tools/build_music.py --bosses-only` to rebuild the
individual themes. The notes are written in the script (one string per bar,
`"E5:1 C5:.5 -:.5"`), the instruments are made of partials, plucked strings (Karplus-Strong) and
noise, with a stone-room reverb whose tail wraps round so every track loops without a seam. Keep
new music in A minor: the scoring sounds climb the A minor pentatonic over it. `Music.java` picks
the track per screen.

## Regenerating everything

    python3 tools/build_assets.py                  # fill in missing files
    python3 tools/build_assets.py cells --force    # redraw one group
    python3 tools/build_assets.py icons --force    # re-import icons from art/pixel/src

Groups: `stones`, `cells`, `boards`, `npc`, `ui`, `logo`, `icons`.

`icons` imports the rule, tool, boss, event and badge pictures from `art/pixel/src/` (pixel art drawn
on a grid and enlarged to 1024 × 1024; Codex made these from `art/pixel/CODEX_PIXEL_BRIEF.md`, the
relics, events and badges from `CODEX_REPLAY_BRIEF.md`). Event scenes and badges also lose the
purple fringe the magenta background leaves at their edge. The script
finds the grid, takes one colour per block, snaps it to the palette and adds the outline (not for
portraits). `--force` overwrites the whole group, hand-edited files included: to re-import a
single icon, delete just that file in `assets/` and run `icons` without `--force`. You can
use this for your own art too: draw large on a 32 × 32 (or 64 × 64) grid with a magenta
(`#ff00ff`) background, put it in `art/pixel/src/<group>/`, run `icons --force`.

## Checking all screens quickly

    mvn -q -pl domino-game exec:java -Dexec.args="--debug --tour"

The tour shows every screen for five seconds each, with a few moves already played, then
the board of every boss, a big play scoring (soul fire, step 21) and the crypt choice in endless
mode (step 22), a broken joint (step 23), stones with ghost pips (step 24) and the window after a plot, won and lost (steps 25, 26), and the patterns window with each pattern's example board (steps 27–35), then the keepsakes (42), a boss's relics (43), every event (44–50), the collection (51–53) and a plot deep down with a relic (54), Ossa's window to level patterns (55), a boss's entrance (56) and a relic's aura at the screen's edges (57). `-Dtour.from=21` starts at a later step. In a table, F1 gives 20 souls and F3 wins
the table at once (with `--debug`). With
`--debug`, F12 then G on the title screen opens the shader gallery (all inlays and cell types).
