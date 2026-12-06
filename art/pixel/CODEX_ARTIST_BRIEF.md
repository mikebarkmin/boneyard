# The Bone Artist for BONEYARD (pixel art)

Use your image generation tool, and code (Python with Pillow is fine) to finish the files.
Save each final image at the given path, relative to the current folder. Do not touch other files.

BONEYARD is a graveyard roguelike played with domino stones carved from bone. Between tables the
player visits the Bone Artist: a woman who works like a tattoo artist, but engraves and enchants
domino stones. She is the game's only friendly character: confident, dry humour, a little spooky,
never sexualised. Adult (around 35-45), sleeves rolled up, tattooed forearms with bone and domino
motifs, a leather apron, a magnifying loupe on a headband, an engraving needle/stylus in one hand.
Original design: do not imitate any existing game character.

Only colours from this palette: #14101e,#261c33,#3b2d48,#5a4a6e,#8b8b9e,#c7c7d6,#ffffff,#0e2a2a,#13403a,#1d5a4c,#2a7a5f,#46a27a,#8fd19e,#7e6a4b,#b39a6e,#d8c093,#f2e2bd,#fff6e0,#5e3414,#9c5a1c,#d08a26,#f5b942,#ffe08a,#4f1030,#8f1d3a,#d6334a,#ff6b6b,#1c2a5c,#2c4f9e,#4a90d9,#8fd3ff,#7c48b8,#c28ae6
True pixel art at native resolution, hard pixels, no blur, no anti-aliasing, no dithering noise,
no text or letters.

## 1. src/bg/studio.png  - exactly 320 x 180 pixels
Her studio at night, seen from slightly above: a workbench with domino stones in vises, engraving
needles and small chisels in a rack, jars of glowing pale-green souls (wisps), candles, a lamp,
tattoo "flash sheets" pinned to the wall (sheets with small domino and bone designs, no letters),
shelves with bones and skulls, a curtain. Warm candle light, cosy but eerie. Keep the MIDDLE
calm and darker (UI cards cover x 20..230, y 30..175 and a panel covers x 242..320); put the
interesting details in the top strip and at the left and right edges.

## 2. src/npc/bone_artist.png  - exactly 64 x 64 pixels, transparent background
Her portrait, head and shoulders, three-quarter view, the loupe on her headband, one hand raising
the engraving needle. Same style as a 64 x 64 character portrait in a pixel-art game: a 1-pixel
dark outline (#14101e) around her, light from the top left, readable at small size.

## Finish
Check the sizes exactly (320x180 and 64x64), print the files you created. If one fails, continue.
