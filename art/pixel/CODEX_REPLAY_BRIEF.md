# Pixel art brief for BONEYARD

Use your image generation tool. Save every image as PNG at the given path, relative to the current folder
(create folders). You may use code (Python with Pillow) only to check sizes and to resize. Do not touch other files.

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
- event portraits: a 64x64 pixel scene, saved as 1024x1024 (each art pixel = 16x16 block).
Keep the object centered with ~2 art pixels of margin.

BONEYARD is a graveyard roguelike with domino stones carved from bone. Everything is old, handmade,
a little eerie but warm; no modern items, no cartoon faces, no gore.

## Ten boss relic icons (32x32 grid, single centered object)
Relics are what a beaten boss leaves behind: precious, a little brighter and more ornate than
ordinary charms, each with a touch of gold (#f5b942 / #ffe08a) or soul-green glow (#8fd19e).
- src/rules/trowel.png — the Mason's trowel: a brass mason's trowel with a worn wooden handle, a dab of mortar on the blade
- src/rules/ledger.png — the Accountant's ledger: a thick closed ledger book bound in green leather with a brass clasp, a quill tucked in
- src/rules/cape.png — the Matador's cape: a folded red-and-gold matador cape draped over a small golden hook
- src/rules/pearl.png — the Purist's pearl: one large perfect white pearl in a silver claw setting, softly glowing
- src/rules/frozen_heart.png — the Frost's heart: an anatomical-style heart made of pale blue ice with frost crystals on it
- src/rules/sack.png — the Hoarder's sack: a bulging burlap sack tied with rope, a few ivory domino tiles peeking out
- src/rules/shard.png — the Mirror's shard: a jagged shard of a silver mirror with a bright glint
- src/rules/loaded_die.png — the Gambler's loaded die: a single ivory bone die (dots only, the face shows six dots) with a tiny drop of lead or gold on one corner
- src/rules/keystone.png — the Collapse's keystone: a wedge-shaped carved keystone of an arch, with a small glowing rune
- src/rules/crown.png — the Boneyard King's crown: a crown made of small bones and gold, with one purple gem (#7c48b8)

## Seven event scenes (64x64 grid, a small scene with a dark background IN THE SCENE is fine, but the area outside a rounded vignette must be magenta)
Encounters on the path between graves at night. Show the scene as a round vignette (like a cameo), roughly circular, about 60 art pixels across, with the night setting inside it; outside the circle pure magenta #ff00ff.
- src/events/grave_robber.png — a hooded grave robber holding a lantern and a sack, by an open grave
- src/events/damp_vault.png — the inside of a damp stone vault: dripping water, green moss and mould on the walls, an old stone shelf with domino tiles
- src/events/gravedigger.png — an old gravedigger leaning on a spade beside a fresh mound of earth, a lantern on the ground
- src/events/bone_dice.png — two ivory bone dice rolling on the flat top of a tombstone, candles beside them
- src/events/vigil.png — a row of lit candles in front of a small grave with flowers; a vigil at night
- src/events/wisp.png — a pale green will-o'-the-wisp floating over dark grass between crooked tombstones
- src/events/coffin.png — an old wooden coffin with its lid slid half open, faint light from inside, dark interior

## Three menu badges (32x32 grid, single centered object)
- src/badges/depth.png — a spade (shovel) stuck in a mound of dark earth, the depth of a grave
- src/badges/daily.png — a hanging lantern with a small sun-and-moon disc on it, one dig per day
- src/badges/collection.png — an open wooden cabinet of curiosities with small shelves holding bones and charms

IMPORTANT: write the final PNGs to exactly these paths inside the current folder (not only to your
own image folder). The files must be exactly 1024x1024; if your tool makes another size, resize it
with Python/Pillow using NEAREST so the pixel grid stays sharp. Print the files you created.
