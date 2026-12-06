# Background scenes for BONEYARD (pixel art)

Use your image generation tool, and code (Python with Pillow is fine) to finish the files.
Save each final image at the given path, relative to the current folder. Do not touch other files.

## Every image
- FINAL FILE SIZE: exactly **320 x 180 pixels**, true pixel art at native resolution
  (one image pixel = one art pixel; the game shows it at 2x). Generate large, then reduce it
  carefully to 320x180 with clean hard pixels: no blur, no anti-aliasing, no dithering noise.
- Only colours from this palette: #14101e,#261c33,#3b2d48,#5a4a6e,#8b8b9e,#c7c7d6,#ffffff,#0e2a2a,#13403a,#1d5a4c,#2a7a5f,#46a27a,#8fd19e,#7e6a4b,#b39a6e,#d8c093,#f2e2bd,#fff6e0,#5e3414,#9c5a1c,#d08a26,#f5b942,#ffe08a,#4f1030,#8f1d3a,#d6334a,#ff6b6b,#1c2a5c,#2c4f9e,#4a90d9,#8fd3ff,#7c48b8,#c28ae6
- Night, moody, low contrast in the MIDDLE of the picture (a game board covers the centre
  roughly from x=100 to x=220, y=10 to y=95, and UI panels cover the left and right 56 pixels).
  Put the most interesting details in the top strip, between centre and panels, and at the bottom.
- No text, letters, digits or UI. Do not imitate any existing game's art.
- Seen from slightly above, like looking over a plot of ground at night.

## Scenes (one per board style)
- src/bg/yard.png       — an old graveyard at night: crooked tombstones, iron fence, a big pale moon top centre, wisps of fog, dark teal-green grass.
- src/bg/mason.png      — a stone quarry at night: cut stone blocks, scaffolding, chisels, lanterns, dusty grey-brown.
- src/bg/accountant.png — a dusty archive crypt: shelves of ledgers, an abacus, candles, faded green.
- src/bg/matador.png    — an empty bullfighting arena at dusk: sand, red wooden barriers, banners, a warm red-orange sky.
- src/bg/purist.png     — a white marble chapel: pillars, tall windows with cold light rays, very clean, white and pale blue.
- src/bg/frost.png      — a frozen graveyard: snow on tombstones, ice crystals, pale blue night, falling snow.
- src/bg/hoarder.png    — a treasure vault: piles of gold coins and chests, a dark stone room lit by gold glints.
- src/bg/mirror.png     — a hall of tall cracked mirrors in the dark, violet and silver reflections.
- src/bg/gambler.png    — a shady back room: card tables, scattered chips and dice, a hanging green lamp.
- src/bg/collapse.png   — a crumbling ruin: broken columns, falling rubble, dust in the air, grey and brown.
- src/bg/king.png       — the royal crypt of the Boneyard King: bone pillars, sarcophagi, purple fog, a throne of bones in the distance.

## Finish
Check every file is exactly 320x180. Print the list of files you created. If one fails, skip it and continue.
