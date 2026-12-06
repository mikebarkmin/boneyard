# Pixel art brief for BONEYARD

Use your image generation tool. Save every image as PNG at the given path, relative to the current folder
(create folders). You may use code (Python with Pillow) only to check sizes. Do not touch other files.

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

## Three new charm icons and one tool icon (32x32 grid, single centered object)
BONEYARD is a graveyard roguelike with domino stones carved from bone; the icons are charms
(talismans) and tools: old, handmade objects, no modern items, no cartoon faces.
- src/rules/crossroads.png — "Crossroads": a weathered wooden crossroads signpost with four arms pointing in four directions, a small skull nailed to the post
- src/rules/paupers_grave.png — "Pauper's Grave": a crude grave marked only by two crossed sticks tied with twine, an empty upturned pocket or a single coin lying in front of it
- src/rules/bare_bones.png — "Bare Bones": two plain, clean white bones crossed, with no decoration at all, simple and honest
- src/tools/mould.png — "Grave Mould": a small clay pot of sickly green-grey mould, a few spores drifting up from it, a wooden spatula leaning in it

IMPORTANT: write the final PNGs to exactly these paths inside the current folder (not only to your
own image folder). Print the files you created.
