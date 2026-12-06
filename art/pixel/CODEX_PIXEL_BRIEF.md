# Pixel art brief for BONEYARD

Use your image generation tool. Save every image as PNG at the given path, relative to the current folder
(create folders). Do not write code. Do not touch other files.

## Style for EVERY image
Clean, readable PIXEL ART in the style of a modern indie game: hard-edged square pixels,
NO anti-aliasing, NO gradients, NO dithering noise, flat colour areas with 2-3 shades per material,
a 1-pixel dark outline (#14101e) around the object, top-left light.
Use ONLY colours from this palette: #14101e, #261c33, #3b2d48, #5a4a6e, #8b8b9e, #c7c7d6, #ffffff, #0e2a2a, #13403a, #1d5a4c, #2a7a5f, #46a27a, #8fd19e, #7e6a4b, #b39a6e, #d8c093, #f2e2bd, #fff6e0, #5e3414, #9c5a1c, #d08a26, #f5b942, #ffe08a, #4f1030, #8f1d3a, #d6334a, #ff6b6b, #1c2a5c, #2c4f9e, #4a90d9, #8fd3ff, #7c48b8, #c28ae6.
The background must be ONE flat solid colour: pure magenta #ff00ff (it becomes transparent).
No text, letters or digits. Do not imitate any existing game's art.

IMPORTANT grid: the art is drawn on a small grid and then shown enlarged, so every art pixel
is an exact square block of the same size:
- icons: a 32x32 pixel sprite, saved as 1024x1024 (each art pixel = 32x32 block).
- boss portraits: a 64x64 pixel sprite, saved as 1024x1024 (each art pixel = 16x16 block).
Keep the object centered with ~2 art pixels of margin.

## House rule icons (32x32 grid, single centered object)
- src/rules/matador_code.png — a red cape over a golden number-seven-shaped sword (no digit text; just the shape of a sword)
- src/rules/muggins.png — a hand with five fingers spread over a golden coin
- src/rules/sniff.png — the skull of a hound with its nose lowered, sniffing at an ivory domino double
- src/rules/long_arm.png — a long mechanical brass arm placing a domino
- src/rules/clockwork.png — brass clock gears with a domino as the clock hand
- src/rules/boneyard_rat.png — a small grey rat carrying a domino on its back
- src/rules/snake_eyes.png — a coiled green snake with two single dots as eyes
- src/rules/surveyor.png — a brass surveyor's theodolite / measuring instrument
- src/rules/purifier.png — a glowing white crystal flask cleaning dark smoke
- src/rules/edge_runner.png — a skeleton's bony foot walking along the edge of a stone ledge
- src/rules/high_roller.png — a stack of gold coins with a crown on top
- src/rules/even_keel.png — a balanced brass scale with two identical dominoes
- src/rules/odd_fellow.png — a quirky top hat with a monocle
- src/rules/domino_effect.png — a row of falling dominoes with motion lines
- src/rules/corner_stone.png — an L-shaped carved stone block with a golden corner
- src/rules/double_trouble.png — two mischievous identical ivory domino doubles winking
- src/rules/all_threes.png — a brass stand holding three ivory domino tiles fanned out like a hand of cards, each tile showing three dark pips (NO triangles, NO pyramid)
- src/rules/heavy_hand.png — a big open palm holding many dominoes
- src/rules/last_call.png — a brass bell ringing with a crescent moon
- src/rules/lucky_seven.png — a four-leaf clover made of ivory domino tiles

## Tool icons (32x32 grid, single centered object)
- src/tools/chisel.png — a stone chisel and a small mallet
- src/tools/saw.png — a small hand saw cutting a domino in half
- src/tools/chalk.png — a stick of blue billiard chalk with dust
- src/tools/paint.png — a paint brush dripping golden paint
- src/tools/scrub.png — a scrubbing brush with soap bubbles
- src/tools/gild.png — a golden leaf and a tiny brush (gold gilding)
- src/tools/glaze.png — a glass bottle of shiny transparent glaze
- src/tools/shuffle.png — two hands shuffling dominoes in a swirl

## Boss portraits (64x64 grid, bust portrait, character centered, magenta background)
- src/bosses/mason.png — The Mason: a stern stonemason with a trowel, dust, brick wall behind.
- src/bosses/accountant.png — The Accountant: thin bookkeeper with visor, abacus, ledgers, green eyeshade.
- src/bosses/matador.png — The Matador: elegant matador in a black-and-gold suit holding a red cape.
- src/bosses/purist.png — The Purist: severe person in white robes holding one perfect white domino double.
- src/bosses/frost.png — The Frost: pale figure with icy blue skin, frost crystals growing on the shoulders.
- src/bosses/hoarder.png — The Hoarder: hunched collector clutching a sack overflowing with gold dominoes.
- src/bosses/mirror.png — The Mirror: masked figure whose face is a cracked silver mirror.
- src/bosses/gambler.png — The Gambler: grinning card-sharp with a top hat, dice rolling between fingers.
- src/bosses/collapse.png — The Collapse: a hooded figure made of crumbling stone tiles falling apart.
- src/bosses/king.png — The Boneyard King: skeletal monarch with a crown made of ivory dominoes, final boss.

## Finish
Print the list of files you created. If one image fails, skip it and continue.
