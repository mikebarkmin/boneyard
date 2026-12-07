# Rage portraits for BONEYARD's bosses (pixel art)

Use your image generation tool. Save every image as PNG at the given path, relative to the current
folder. You may use code (Python with Pillow) to check sizes, to resize, and to snap colours to the
palette. Do not touch any other file; in particular never overwrite the existing src/bosses/<id>.png.

A boss fight in BONEYARD has two halves. When the player pays the boss's tribute the first time, the
boss RAGES for the second half. For each boss, draw its RAGE portrait: the SAME character as its
existing portrait (look at src/bosses/<id>.png first and keep its design, costume, colours, framing,
size and pose close, so the player instantly sees it is the same boss), but furious and powered up:
- an angrier face (bared teeth, furrowed brow; no gore, no blood),
- eyes glowing (#ff6b6b or the boss's own accent colour),
- a crimson aura or embers around the silhouette (#8f1d3a, #d6334a, #ff6b6b),
- one boss-specific escalation, listed below.

## Style for EVERY image (same as the existing portraits)
Clean, readable PIXEL ART in the style of a modern indie game: hard-edged square pixels,
NO anti-aliasing, NO gradients, NO dithering noise, flat colour areas with 2-3 shades per material,
a 1-pixel dark outline (#14101e) around the figure, top-left light.
Use ONLY colours from this palette: #14101e, #261c33, #3b2d48, #5a4a6e, #8b8b9e, #c7c7d6, #ffffff, #0e2a2a, #13403a, #1d5a4c, #2a7a5f, #46a27a, #8fd19e, #7e6a4b, #b39a6e, #d8c093, #f2e2bd, #fff6e0, #5e3414, #9c5a1c, #d08a26, #f5b942, #ffe08a, #4f1030, #8f1d3a, #d6334a, #ff6b6b, #1c2a5c, #2c4f9e, #4a90d9, #8fd3ff, #7c48b8, #c28ae6.
The background must be ONE flat solid colour: pure magenta #ff00ff (it becomes transparent).
No text, letters or digits. Do not imitate any existing game's art.

IMPORTANT grid: a 64x64 pixel sprite, saved as 1024x1024 (each art pixel = an exact 16x16 block),
exactly like the existing src/bosses/*.png. Keep the figure centered with ~2 art pixels of margin;
the aura may use that margin.

## The ten rage portraits
- src/bosses/mason_rage.png — The Mason: trowel raised like a weapon, the brick wall behind him cracking, bricks and dust flying.
- src/bosses/accountant_rage.png — The Accountant: eyeshade glowing red, ledger pages torn and swirling, abacus beads scattering.
- src/bosses/matador_rage.png — The Matador: cape whipped wide and blazing crimson, a drawn sword, embers in the air.
- src/bosses/purist_rage.png — The Purist: white robes blazing with harsh white light, the perfect domino double held high and shining.
- src/bosses/frost_rage.png — The Frost: a blizzard around them, huge jagged ice spikes on the shoulders, eyes burning icy white-blue.
- src/bosses/hoarder_rage.png — The Hoarder: snarling, clutching the sack tight, gold dominoes spilling, greedy glowing eyes.
- src/bosses/mirror_rage.png — The Mirror: the mirror face shattered wider, shards floating out, a red glow behind the cracks.
- src/bosses/gambler_rage.png — The Gambler: a manic grin, top hat askew, dice and cards exploding outward.
- src/bosses/collapse_rage.png — The Collapse: the stone body breaking apart violently, tiles flying, a red glow in the cracks.
- src/bosses/king_rage.png — The Boneyard King: the domino crown blazing, a sceptre raised, a storm of bones and ivory stones around him.

## Finish
Check that each file is exactly 1024x1024 with 16x16 blocks and only palette colours plus the
magenta background; fix by snapping if needed. Print the list of files you created. If one image
fails, skip it and continue with the next.
