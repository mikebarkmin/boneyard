# The Boneyard King's three stages (pixel art)

Use your image generation tool. Save every image as PNG at the given path, relative to the current
folder. You may use code (Python with Pillow) to check sizes, to resize, and to snap colours to the
palette. Do not touch any other file; never change src/bosses/king.png.

The Boneyard King is BONEYARD's final boss. His fight now has THREE stages, and his portrait changes
at each one. Look at src/bosses/king.png (stage 1) and the current src/bosses/king_rage.png first.
The three portraits must read as ONE escalation of the same character (same skeletal monarch, same
crown of ivory domino tiles, same robe colours, same framing and size), each clearly stronger:

1. src/bosses/king.png — stage 1, unchanged: the calm, regal King.
2. src/bosses/king_rage.png — stage 2, REDRAW it as the middle step: the King wakes in anger. Eyes
   glowing red (#ff6b6b), jaw open in a snarl, the crown's domino tiles glowing, a sceptre raised,
   a crimson aura (#8f1d3a, #d6334a) and a few bones and domino stones lifting around him. Clearly
   angrier than stage 1, but not yet at full power: keep the robe and body intact.
3. src/bosses/king_final.png — stage 3, NEW: his true form, the climax of the whole game. The robe
   torn open to show a ribcage burning with pale soul fire (#8fd19e, #46a27a, #fff6e0 core), the
   crown grown into a tall jagged crown of many domino tiles blazing gold (#f5b942, #ffe08a),
   eyes blazing white-green, a storm of bones and domino stones orbiting him, cracks of light in his
   skull. Majestic and terrifying; no gore, no blood. Fill more of the frame than stage 2.

## Style for EVERY image (same as the existing portraits)
Clean, readable PIXEL ART in the style of a modern indie game: hard-edged square pixels,
NO anti-aliasing, NO gradients, NO dithering noise, flat colour areas with 2-3 shades per material,
a 1-pixel dark outline (#14101e) around the figure, top-left light.
Use ONLY colours from this palette: #14101e, #261c33, #3b2d48, #5a4a6e, #8b8b9e, #c7c7d6, #ffffff, #0e2a2a, #13403a, #1d5a4c, #2a7a5f, #46a27a, #8fd19e, #7e6a4b, #b39a6e, #d8c093, #f2e2bd, #fff6e0, #5e3414, #9c5a1c, #d08a26, #f5b942, #ffe08a, #4f1030, #8f1d3a, #d6334a, #ff6b6b, #1c2a5c, #2c4f9e, #4a90d9, #8fd3ff, #7c48b8, #c28ae6.
The background must be ONE flat solid colour: pure magenta #ff00ff (it becomes transparent).
No text, letters or digits. Do not imitate any existing game's art.

IMPORTANT grid: a 64x64 pixel sprite, saved as 1024x1024 (each art pixel = an exact 16x16 block),
exactly like the existing src/bosses/*.png. Keep the figure centered with ~2 art pixels of margin.

## Finish
Check both files are exactly 1024x1024 with 16x16 blocks and only palette colours plus the magenta
background; fix by snapping if needed. Print the files you created.
