#!/usr/bin/env python3
"""Builds Boneyard's pixel art.

Run from the repository root:

    python3 tools/build_assets.py                 # make every asset that is still missing
    python3 tools/build_assets.py cells --force   # redraw one group, overwriting
    python3 tools/build_assets.py stones icons    # several groups

Groups: stones, cells, boards, npc, ui, logo, icons.

The game reads its pictures from domino-game/src/main/resources/assets. Those PNG files are
the real art: open one in Aseprite (or any pixel editor), change it, save, start the game.
This script only fills in files that are missing, so it never overwrites your work unless
you pass --force. The palette is art/pixel/palette.gpl; see ART.md for every size.

Stones are the exception: there are 55 per theme, so they are composed from two small
templates per theme in art/pixel/templates (a blank body and a sheet with the ten pip faces).
Edit a template and run "stones --force" to restyle every stone of that theme at once.
"""
from __future__ import annotations

import os
import zlib
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "domino-game", "src", "main", "resources", "assets")
PIXEL = os.path.join(ROOT, "art", "pixel")
TEMPLATES = os.path.join(PIXEL, "templates")
SRC = os.path.join(PIXEL, "src")          # pixel art drawn on a grid and enlarged (from Codex)
FORCE = "--force" in sys.argv

# ---- the palette -----------------------------------------------------------------------------

HEX = [l.strip() for l in open(os.path.join(PIXEL, "palette.hex")) if l.strip()]
PALETTE = [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in HEX]
(INK0, INK1, INK2, GREY3, GREY4, GREY5, WHITE,
 TEAL0, TEAL1, TEAL2, TEAL3, TEAL4, MINT,
 BONE0, BONE1, BONE2, BONE3, BONE4,
 BRASS0, BRASS1, BRASS2, BRASS3, BRASS4,
 RED0, RED1, RED2, RED3,
 BLUE0, BLUE1, BLUE2, BLUE3,
 PURP0, PURP1) = PALETTE
CLEAR = (0, 0, 0, 0)


def rgba(c, a=255):
    return c + (a,) if len(c) == 3 else c


def out(*parts: str) -> str:
    path = os.path.join(OUT, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    return path


def save(img: Image.Image, path: str, always: bool = False) -> bool:
    """Writes a picture unless it exists already (hand-edited art wins) or --force is given."""
    if os.path.exists(path) and not FORCE and not always:
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    return True


def canvas(w: int, h: int, fill=CLEAR) -> Image.Image:
    return Image.new("RGBA", (w, h), rgba(fill) if fill != CLEAR else CLEAR)


def rect(img, x0, y0, x1, y1, c):
    """Fills a rectangle, both corners inclusive."""
    ImageDraw.Draw(img).rectangle((x0, y0, x1, y1), fill=rgba(c))


def px(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), rgba(c))


def plot(img, x, y, rows, colors):
    """Draws a small sprite given as strings; each character is a key into colors, '.' is empty."""
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != "." and ch != " ":
                px(img, x + i, y + j, colors[ch])


def outline(img: Image.Image, c=INK0) -> Image.Image:
    """Adds a 1 px outline around every opaque area (4-neighbourhood)."""
    src = img.copy()
    w, h = img.size
    a = src.getchannel("A").load()
    for y in range(h):
        for x in range(w):
            if a[x, y] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and a[nx, ny] > 0:
                        img.putpixel((x, y), rgba(c))
                        break
    return img


def nearest(c):
    return min(PALETTE, key=lambda p: (p[0] - c[0]) ** 2 * 3 + (p[1] - c[1]) ** 2 * 4 + (p[2] - c[2]) ** 2 * 2)


# ---- stones ------------------------------------------------------------------------------------
# A stone is 20 x 40: a body 18 x 38 with a 1 px outline, top half rows 1-19, bottom half 20-38.

STONE_W, STONE_H = 20, 40
PIP_SPOTS = [4, 9, 14]  # x and y of the 2 x 2 pips inside a 20 x 20 half
PIP_LAYOUT = {
    0: [],
    1: [(1, 1)],
    2: [(0, 0), (2, 2)],
    3: [(0, 0), (1, 1), (2, 2)],
    4: [(0, 0), (2, 0), (0, 2), (2, 2)],
    5: [(0, 0), (2, 0), (1, 1), (0, 2), (2, 2)],
    6: [(0, 0), (0, 1), (0, 2), (2, 0), (2, 1), (2, 2)],
    7: [(0, 0), (0, 1), (0, 2), (2, 0), (2, 1), (2, 2), (1, 1)],
    8: [(0, 0), (1, 0), (2, 0), (0, 1), (2, 1), (0, 2), (1, 2), (2, 2)],
    9: [(x, y) for y in range(3) for x in range(3)],
}
# Every bag is a set dug up from the boneyard, carved from its own material.
# theme: light edge, body, shade, divider, pip, pip shine (or None), grain, corner (or None)
THEMES = {
    "bone": (BONE4, BONE3, BONE2, BONE1, INK1, None, BONE2, None),           # ivory bone, ebony pips
    "ebony": (GREY3, INK2, INK1, BONE1, BONE4, None, INK1, None),            # black ebony, bone pips
    "gilded": (BONE3, BONE2, BONE1, BRASS2, BRASS0, BRASS1, BONE3, BRASS3),  # yellowed bone, gold leaf
    "marrow": (BONE4, BONE3, RED2, RED1, RED1, RED3, BONE2, None),            # bone stained with marrow
    "ghost": (WHITE, BLUE3, BLUE2, BLUE2, BLUE0, None, GREY5, None),         # pale, spectral bone
    "charnel": (BONE2, BONE1, BONE0, INK2, INK0, None, BONE0, None),        # old charnel-house bone, double-nine
    "jet": (PURP0, INK1, INK0, GREY4, GREY5, WHITE, INK2, GREY4),          # polished jet, silver pips
    "ash": (GREY5, GREY4, GREY3, INK2, INK0, None, GREY3, None),           # ash-grey bone
}
OUTLINE = INK0
# a few pixels of grain on every stone: never on a pip, the same on every stone of a theme
GRAIN = [(3, 7), (12, 6), (7, 13), (16, 11), (11, 16), (7, 26), (12, 31), (16, 24), (3, 30), (8, 35)]


def stone_body(theme: str) -> Image.Image:
    light, body, shade, divider, _pip, _shine, grain, corner = THEMES[theme]
    img = canvas(STONE_W, STONE_H)
    rect(img, 1, 1, 18, 38, OUTLINE)
    rect(img, 2, 2, 17, 37, body)
    for x, y in GRAIN:
        px(img, x, y, grain)
        if theme == "ebony":            # wood grain runs along the stone
            px(img, x, y + 1, grain)
    rect(img, 2, 2, 17, 2, light)      # light from the top left
    rect(img, 2, 2, 2, 36, light)
    rect(img, 3, 37, 17, 37, shade)    # shade at the bottom right
    rect(img, 17, 3, 17, 37, shade)
    for x, y in ((1, 1), (18, 1), (1, 38), (18, 38)):  # round the corners
        px(img, x, y, CLEAR)
    for x, y in ((2, 2), (17, 2), (2, 37), (17, 37)):
        px(img, x, y, corner or OUTLINE)
    if corner:                         # gold leaf on the corners
        for x, y in ((3, 2), (2, 3), (16, 2), (17, 3), (3, 37), (2, 36), (16, 37), (17, 36)):
            px(img, x, y, corner)
    rect(img, 4, 19, 15, 19, divider)  # the line between the halves, with a brass pin
    px(img, 9, 19, BRASS3)
    px(img, 10, 19, BRASS3)
    return img


def stone_faces(theme: str) -> Image.Image:
    """Ten 20 x 20 faces side by side: the pips for 0 to 9."""
    pip, shine = THEMES[theme][4], THEMES[theme][5]
    sheet = canvas(STONE_W * 10, STONE_W)
    for n in range(10):
        for gx, gy in PIP_LAYOUT[n]:
            x, y = n * STONE_W + PIP_SPOTS[gx], PIP_SPOTS[gy]
            rect(sheet, x, y, x + 1, y + 1, pip)
            if shine:
                px(sheet, x, y, shine)
    return sheet


def stone_back(theme: str) -> Image.Image:
    """The back of a stone: a skull over crossed bones."""
    _light, body, _shade, divider, pip, _shine, _grain, _corner = THEMES[theme]
    img = stone_body(theme)
    rect(img, 4, 19, 15, 19, body)
    px(img, 9, 19, body)
    px(img, 10, 19, body)
    for i in range(10):                 # crossed bones
        px(img, 5 + i, 18 + i, divider)
        px(img, 14 - i, 18 + i, divider)
    for x, y in ((4, 17), (5, 16), (15, 17), (14, 16), (4, 28), (5, 29), (15, 28), (14, 29)):
        px(img, x, y, divider)
    plot(img, 7, 11, [".bbbb.", "bbbbbb", "beebeb", "bbbbbb", ".bttb.", ".b..b."],
         {"b": divider, "e": pip, "t": pip})
    return img


def template(name: str, make) -> Image.Image:
    path = os.path.join(TEMPLATES, name)
    if not os.path.exists(path):
        os.makedirs(TEMPLATES, exist_ok=True)
        make().save(path)
    return Image.open(path).convert("RGBA")


def build_stones() -> None:
    for theme in THEMES:
        body = template(f"stone_{theme}.png", lambda: stone_body(theme))
        faces = template(f"faces_{theme}.png", lambda: stone_faces(theme))
        n = 0
        for low in range(10):
            for high in range(low, 10):
                img = body.copy()
                img.alpha_composite(faces.crop((low * 20, 0, low * 20 + 20, 20)), (0, 0))
                bottom = faces.crop((high * 20, 0, high * 20 + 20, 20))
                img.alpha_composite(bottom, (0, 20))
                n += save(img, out("stones", theme, f"{low}_{high}.png"), always=FORCE)
        save(stone_back(theme), out("stones", theme, "back.png"))
        print(f"stones/{theme}: {n} written")


# ---- cells -------------------------------------------------------------------------------------
# A cell is 20 x 20. The felt is drawn by a shader underneath, so cells are mostly transparent
# frames with a symbol.

CELL = 20


def cell_base(fill=TEAL1, edge=TEAL0, light=TEAL2) -> Image.Image:
    img = canvas(CELL, CELL)
    rect(img, 0, 0, 19, 19, edge)
    rect(img, 1, 1, 18, 18, fill)
    rect(img, 1, 1, 18, 1, light)
    rect(img, 1, 1, 1, 18, light)
    return img


SYMBOLS = {
    # 7 x 7 symbols, drawn in the middle of a cell
    "plus": ["..r..", "..r..", "rrrrr", "..r..", "..r.."],
    "minus": ["rrrrr"],
    "cross": ["p...p", ".p.p.", "..p..", ".p.p.", "p...p"],
    "coin": [".yyy.", "yYYYy", "yYyYy", "yYYYy", ".yyy."],
    "two": ["b.b", "...", "b.b"],
    "echo": [".ppp.", "p...p", "p.p.p", "p...p", ".ppp."],
    "die": ["wwwww", "wkwkw", "wwwww", "wkwkw", "wwwww"],
}
SYMBOL_COLORS = {"r": RED2, "p": PURP1, "y": BRASS2, "Y": BRASS4, "b": BONE4, "w": BONE4, "k": INK1}


def symbol(img, name, colors=None):
    rows = SYMBOLS[name]
    w, h = len(rows[0]), len(rows)
    plot(img, (CELL - w) // 2, (CELL - h) // 2, rows, colors or SYMBOL_COLORS)


OBJECTS = {
    # Special cells are objects lying on the ground of the board style (see build_boards), so
    # these pictures are transparent apart from the object. 20 x 20, the object in the middle.
    # A coloured corner mark says good (brass) or bad (red) at a glance.
    "bonus": [            # a red candle: +Mult
        "....................",
        "....................",
        "....................",
        ".........y..........",
        "........yYy.........",
        "........yWy.........",
        ".........y..........",
        ".........k..........",
        "........rrrk........",
        "........RRrk........",
        "........Rrrk........",
        "........Rrrk........",
        "........Rrrk........",
        "......kRRrrrkk......",
        ".....kbbbbbbbbk.....",
        "......kkkkkkkk......",
    ],
    "double_pip": [       # the same pip twice, on two little bone tiles: the half counts twice
        "....................",
        "....................",
        "....................",
        "....................",
        "...kkkkkk..kkkkkk...",
        "..kWWWWWbkkWWWWWbk..",
        "..kWWWWWbkkWWWWWbk..",
        "..kWWkkWbkkWWkkWbk..",
        "..kWWkkWbkkWWkkWbk..",
        "..kWWWWWbkkWWWWWbk..",
        "..kbbbbbbkkbbbbbbk..",
        "...kkkkkk..kkkkkk...",
    ],
    "gold": [             # a wisp: a lost soul to collect (+souls)
        "....................",
        "....................",
        ".........k..........",
        "........kWk.........",
        "........kWk.........",
        ".......kWWMk........",
        "......kWWMMk........",
        "......kWMMMMk.......",
        ".....kWMMMMMMk......",
        ".....kMMkMMkMk......",
        ".....kMMkMMkMk......",
        ".....kMMMMMMMk......",
        "......kMMMMMk.......",
        ".......kmmmk........",
        "........kkk.........",
    ],
    "echo": [             # a ghost: the stone is scored twice
        "....................",
        "....................",
        "....................",
        "........kkkk........",
        ".......kWWWWk.......",
        "......kWWWWWWk......",
        "......kWkWWkWk......",
        "......kWkWWkWk......",
        "......kWWWWWWk......",
        "......kWWWWWPk......",
        "......kWWWWWPk......",
        "......kWPWWPPk......",
        "......kPkPPkPk......",
        "......k.k..k.k......",
    ],
    "dice": [             # a bone die
        "....................",
        "....................",
        "....................",
        "....................",
        "......kkkkkkkk......",
        ".....kWWWWWWWbk.....",
        ".....kWkWWWWWbk.....",
        ".....kWWWWWWWbk.....",
        ".....kWWWkWWWbk.....",
        ".....kWWWWWWWbk.....",
        ".....kWWWWWkWbk.....",
        ".....kbbbbbbbbk.....",
        "......kkkkkkkk......",
    ],
    "curse": [            # a purple rune circle burnt into the ground
        "....................",
        "....................",
        "....................",
        ".......pppppp.......",
        "......p......p......",
        ".....p...PP...p.....",
        ".....p..P..P..p.....",
        ".....p.PPPPPP.p.....",
        ".....p...PP...p.....",
        ".....p..P..P..p.....",
        "......p.P..P.p......",
        ".......pppppp.......",
    ],
    "minus": [            # a broken red bone: -Mult
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "....kk..............",
        "...kWWk.........kk..",
        "...kWWWkk......kWWk.",
        "....kkWWWkk..kkWWWk.",
        "......kkrrRk.kRWkk..",
        "........kRk.kRRk....",
        ".........k...kk.....",
    ],
    "cracked": [          # an open grave; its rim glows (the shader looks for orange)
        "....................",
        "....................",
        "....................",
        "....dddddddddddd....",
        "...dooooooooooood...",
        "...dokkkkkkkkkkod...",
        "...dokKKKKKKKKkod...",
        "...dokKkkkkkkKkod...",
        "...dokkkkkkkkkkod...",
        "...dokkkkkkkkkkod...",
        "...dokkkkkkkkkkod...",
        "...dooooooooooood...",
        "....dddddddddddd....",
    ],
}
OBJECT_COLORS = {"k": INK0, "K": INK1, "d": BONE0, "M": MINT, "m": TEAL4, "y": BRASS3, "Y": BRASS4, "W": BONE4, "b": BONE2, "r": RED2, "R": RED1,
                 "p": PURP1, "P": PURP1, "o": BRASS2}
OBJECT_COLORS_BY = {"curse": {"p": PURP1, "P": RED3}, "echo": {"P": BLUE3, "W": WHITE}, "gold": {"W": WHITE}}
GOOD = {"bonus", "double_pip", "gold", "echo"}
BAD = {"curse", "minus", "cracked"}


def cell_object(name: str) -> Image.Image:
    img = canvas(CELL, CELL)
    colors = dict(OBJECT_COLORS, **OBJECT_COLORS_BY.get(name, {}))
    rows = OBJECTS[name]
    plot(img, 0, (CELL - len(rows)) // 2 + 1, rows, colors)
    mark = BRASS3 if name in GOOD else RED2 if name in BAD else None
    if mark:                              # corner marks: readable on every ground
        for x, y, dx, dy in ((0, 0, 1, 1), (19, 0, -1, 1), (0, 19, 1, -1), (19, 19, -1, -1)):
            px(img, x, y, mark)
            px(img, x + dx, y, mark)
            px(img, x, y + dy, mark)
    return img


def build_cells() -> None:
    cells = {name: cell_object(name) for name in OBJECTS}
    for name, img in cells.items():
        save(img, out("cells", name + ".png"))
    # NORMAL and WALL come from the board style (boards/<style>/ground_*.png and wall.png)

    img = canvas(CELL, CELL)             # fog: grey swirls hiding the ground
    for y in range(20):
        for x in range(20):
            band = (x * 3 + y * 5) % 11
            if band < 6:
                px(img, x, y, GREY4 if band < 2 else GREY3)
            elif (x * 7 - y * 2) % 13 == 0:
                px(img, x, y, GREY5)
    save(img, out("cells", "fog.png"))

    img = canvas(CELL, CELL)             # open end: brass corner brackets
    for x, y, dx, dy in ((0, 0, 1, 1), (19, 0, -1, 1), (0, 19, 1, -1), (19, 19, -1, -1)):
        for i in range(4):
            px(img, x + dx * i, y, BRASS4)
            px(img, x, y + dy * i, BRASS4)
    save(img, out("cells", "end.png"))

    img = canvas(CELL, CELL)             # candidate: where the selected stone may go
    rect(img, 0, 0, 19, 0, BRASS3); rect(img, 0, 19, 19, 19, BRASS3)
    rect(img, 0, 0, 0, 19, BRASS3); rect(img, 19, 0, 19, 19, BRASS3)
    save(img, out("cells", "candidate.png"))

    badges = {  # restrictions: a 7 x 7 badge in the top right corner
        "doubles": ["b.b", "...", "b.b"],
        "even": ["bbb", "..b", "bbb", "b..", "bbb"],
        "low": ["bbb", "..b", ".bb", "..b", "bbb"],
        "seven": ["bbb", "..b", ".b.", ".b.", ".b."],
    }
    for name, rows in badges.items():
        img = canvas(CELL, CELL)
        rect(img, 12, 1, 18, 7 if len(rows) == 3 else 8, INK0)
        rect(img, 12, 1, 18, 1, BRASS2)
        plot(img, 14, 3 if len(rows) == 5 else 3, rows, {"b": BRASS4})
        save(img, out("cells", f"restrict_{name}.png"))
    print("cells: done")


# ---- boards -----------------------------------------------------------------------------------
# A board style is a folder assets/boards/<style>/ with
#   ground_0.png .. ground_3.png  20 x 20  the ground of a free cell, four variants mixed at random
#   wall.png                      20 x 20  what stands on a WALL cell (a tombstone in the yard)
#   frame.png                     16 x 16  nine-slice frame around the board (4 px border)
#   bg.png                        320 x 180  the scene behind everything, shown at 2x (optional)
# Every table uses "yard"; each boss brings its own style named after it. A missing file falls back
# to the yard's file, so a new style can start with just a bg.png or just a wall.

# style: base, dark (cell edge), light, specks [(colour, how many per tile)], kind of ground
BOARDS = {
    "yard": (TEAL1, TEAL0, TEAL2, [(TEAL2, 5), (BONE0, 2), (TEAL3, 1)], "grass"),
    "mason": (BONE1, BONE0, BONE2, [(BONE2, 3), (BONE0, 2)], "flags"),
    "accountant": (BRASS0, INK1, BONE0, [(INK2, 3)], "boards"),
    "matador": (BONE1, BONE0, BONE2, [(BONE0, 5), (BONE2, 3)], "sand"),
    "purist": (GREY4, GREY3, GREY5, [(GREY3, 2)], "tiles"),
    "frost": (BLUE3, BLUE2, WHITE, [(WHITE, 5), (BLUE2, 2)], "snow"),
    "hoarder": (INK2, INK1, GREY3, [(BRASS2, 2), (BRASS3, 1), (GREY3, 2)], "flags"),
    "mirror": (INK2, INK1, PURP0, [(BLUE3, 1), (PURP0, 2)], "tiles"),
    "gambler": (TEAL2, TEAL1, TEAL3, [(TEAL1, 4)], "baize"),
    "collapse": (BONE0, INK2, BONE1, [(GREY3, 4), (INK2, 3), (BONE1, 2)], "rubble"),
    "king": (INK1, INK0, PURP0, [(PURP0, 3), (BONE0, 1)], "flags"),
}


def rng(seed: int):
    """A tiny repeatable random generator, so the tiles look the same on every build."""
    state = [seed * 2654435761 % 2**32 or 1]

    def next_int(n: int) -> int:
        state[0] = (state[0] * 1103515245 + 12345) % 2**31
        return state[0] % n
    return next_int


def ground(style: str, variant: int) -> Image.Image:
    base, dark, light, specks, kind = BOARDS[style]
    r = rng(zlib.crc32(f"{style}{variant}".encode()) % 9973 + 7)
    img = canvas(CELL, CELL, base)
    if kind == "flags":                   # flagstones: a joint on the right and bottom
        if variant % 2 == 1:
            rect(img, 0, 9, 19, 9, dark)
        rect(img, 1, 1, 18, 1, light)
    elif kind == "boards":                # floor boards running across
        for y in (4, 9, 14):
            rect(img, 0, y, 19, y, dark)
        px(img, 3 + variant * 4, 4, light)
    elif kind == "tiles":                 # polished tiles with a shine
        rect(img, 1, 1, 18, 1, light)
        rect(img, 1, 1, 1, 18, light)
        if variant == 2:
            for i in range(5):
                px(img, 12 + i, 5 + i, light)
    elif kind == "snow":                  # drifts
        for x in range(0, 20):
            y = 13 + (x + variant * 3) % 7 // 3
            px(img, x, y, BLUE2)
    elif kind == "rubble":                # cracked stone with pebbles
        x, y = r(14) + 2, r(14) + 2
        for i in range(5):
            px(img, x + i, y + (i % 2), dark)
    elif kind == "baize":                 # cloth: a faint weave
        for y in range(0, 20, 2):
            for x in range(y % 4 // 2, 20, 2):
                px(img, x, y, dark)
    for colour, count in specks:          # specks, grass tufts, pebbles
        for _ in range(count + variant % 2):
            x, y = r(16) + 2, r(16) + 2
            px(img, x, y, colour)
            if kind == "grass":           # a tuft is two blades
                px(img, x + 1, y - 1, colour)
    # the cell edge: dark on the right and bottom, so the grid reads without lines everywhere
    rect(img, 19, 0, 19, 19, dark)
    rect(img, 0, 19, 19, 19, dark)
    return img


WALLS = {
    "yard": [              # a tombstone with a cross
        "....................",
        "......kkkkkkkk......",
        ".....kGGGGGGGGk.....",
        "....kGGGGWGGGGgk....",
        "....kGGGGWGGGGgk....",
        "....kGGWWWWWGGgk....",
        "....kGGGGWGGGGgk....",
        "....kGGGGWGGGGgk....",
        "....kGGGGGGGGGgk....",
        "....kGGgGGGgGGgk....",
        "....kGGGGGGGGGgk....",
        "....kGGGGGGGGGgk....",
        "....kGGGGGGGGGgk....",
        "....kgggggggggg k...",
        "...kkkkkkkkkkkkkk...",
        "...kTTTtTTTTtTTTk...",
        "....kkkkkkkkkkkk....",
    ],
    "mason": [             # a pile of cut stone blocks
        "....................",
        "....................",
        "....................",
        ".......kkkkkkk......",
        ".......kGGGGGgk.....",
        ".......kGGGGGgk.....",
        ".......kgggggk......",
        "...kkkkkkkkkkkkkk...",
        "...kGGGGGgkGGGGGgk..",
        "...kGGGGGgkGGGGGgk..",
        "...kGGGGGgkGGGGGgk..",
        "...kgggggkkgggggkk..",
        "..kkkkkkkkkkkkkkkk..",
        "..kGGGGGgkGGGGGGgk..",
        "..kGGGGGgkGGGGGGgk..",
        "..kgggggkkggggggkk..",
        "...kkkkkkkkkkkkkk...",
    ],
    "accountant": [        # a stack of ledgers
        "....................",
        "....................",
        "....................",
        "....kkkkkkkkkkk.....",
        "....kRRRRRRRRRWk....",
        "....kRRRRRRRRRWk....",
        "...kkkkkkkkkkkkk....",
        "...kBBBBBBBBBBWk....",
        "...kBBBBBBBBBBWk....",
        "....kkkkkkkkkkkkk...",
        "....kTTTTTTTTTTWk...",
        "....kTTTTTTTTTTWk...",
        "...kkkkkkkkkkkkkk...",
        "...kRRRRRRRRRRRWk...",
        "...kRRRRRRRRRRRWk...",
        "...kkkkkkkkkkkkkk...",
    ],
    "matador": [           # a red wooden barrier
        "....................",
        "....................",
        "....................",
        "..kkkkkkkkkkkkkkkk..",
        "..kRRRRRRRRRRRRRRk..",
        "..kYYYYYYYYYYYYYYk..",
        "..kRRRRRRRRRRRRRRk..",
        "..kRRRRRRRRRRRRRRk..",
        "..krrrrrrrrrrrrrrk..",
        "..kRRRRRRRRRRRRRRk..",
        "..kRRRRRRRRRRRRRRk..",
        "..krrrrrrrrrrrrrrk..",
        "..kkkkkkkkkkkkkkkk..",
        "...kk..........kk...",
        "...kk..........kk...",
        "...kk..........kk...",
    ],
    "purist": [            # a marble pillar
        "....................",
        "....kkkkkkkkkkkk....",
        "....kWWWWWWWWWWk....",
        "....kkkkkkkkkkkk....",
        ".....kWGWGWGWGk.....",
        ".....kWGWGWGWGk.....",
        ".....kWGWGWGWGk.....",
        ".....kWGWGWGWGk.....",
        ".....kWGWGWGWGk.....",
        ".....kWGWGWGWGk.....",
        ".....kWGWGWGWGk.....",
        ".....kWGWGWGWGk.....",
        "....kkkkkkkkkkkk....",
        "....kWWWWWWWWWWk....",
        "...kkkkkkkkkkkkkk...",
        "...kWWWWWWWWWWWWk...",
        "...kkkkkkkkkkkkkk...",
    ],
    "frost": [             # a block of ice
        "....................",
        "....................",
        "....kkkkkkkkkkk.....",
        "...kWWWWWWWWWWBk....",
        "...kWBBBBBBBBBbk....",
        "...kWBWBBBBBBBbk....",
        "...kWBBWBBBBBBbk....",
        "...kWBBBBBBBBBbk....",
        "...kWBBBBBBWBBbk....",
        "...kWBBBBBBBWBbk....",
        "...kWBBBBBBBBBbk....",
        "...kWBBBBBBBBBbk....",
        "...kBbbbbbbbbbbk....",
        "....kkkkkkkkkkk.....",
    ],
    "hoarder": [           # a treasure chest
        "....................",
        "....................",
        "....................",
        "....kkkkkkkkkkkk....",
        "...kTTTTTTTTTTTTk...",
        "...kTYTTTTTTTTYTk...",
        "...kkkkkkkkkkkkkk...",
        "...kTYTTTYYTTTYTk...",
        "...kTYTTTkkTTTYTk...",
        "...kTYTTTTTTTTYTk...",
        "...kTYTTTTTTTTYTk...",
        "...ktYtttttttYttk...",
        "...kkkkkkkkkkkkkk...",
    ],
    "mirror": [            # a tall mirror in a frame
        "....................",
        "......kkkkkkkk......",
        ".....kYYYYYYYYk.....",
        ".....kYBBBBBBYk.....",
        ".....kYBWBBBBYk.....",
        ".....kYBBWBBBYk.....",
        ".....kYBBBWBBYk.....",
        ".....kYBBBBBBYk.....",
        ".....kYBWBBBBYk.....",
        ".....kYBBWBBBYk.....",
        ".....kYBBBBBBYk.....",
        ".....kYBBBBBBYk.....",
        ".....kYYYYYYYYk.....",
        "......kkkkkkkk......",
        ".......k....k.......",
    ],
    "gambler": [           # a stack of chips
        "....................",
        "....................",
        "....................",
        "......kkkkkkkk......",
        ".....kRWRRRRWRk.....",
        ".....kkkkkkkkkk.....",
        ".....kBWBBBBWBk.....",
        ".....kkkkkkkkkk.....",
        ".....kRWRRRRWRk.....",
        ".....kkkkkkkkkk.....",
        ".....kYWYYYYWYk.....",
        ".....kkkkkkkkkk.....",
        ".....kRWRRRRWRk.....",
        "......kkkkkkkk......",
    ],
    "collapse": [          # a broken column lying on its side
        "....................",
        "....................",
        "....................",
        "....................",
        "....................",
        "..kkkkkkkkkk.kkkk...",
        ".kGWGWGWGWGgkGWGgk..",
        ".kGWGWGWGWGgkGWGgk..",
        ".kGWGWGWGWGgkGWGgk..",
        ".kGWGWGWGWGgkGWGgk..",
        ".kggggggggggkgggg k.",
        "..kkkkkkkkkk.kkkk...",
        "....................",
        "...kk.......k.kk....",
    ],
    "king": [              # a sarcophagus with a skull
        "....................",
        ".....kkkkkkkkkk.....",
        "....kPPPPPPPPPPk....",
        "....kPPkWWWWkPPk....",
        "....kPkWWWWWWkPk....",
        "....kPkWkWWkWkPk....",
        "....kPkWWWWWWkPk....",
        "....kPPkWkkWkPPk....",
        "....kPPPPPPPPPPk....",
        "....kPYYYYYYYYPk....",
        "....kPPPPPPPPPPk....",
        "....kPPPPPPPPPPk....",
        "....kPPPPPPPPPPk....",
        "....kpppppppppppk...",
        "....kkkkkkkkkkkk....",
    ],
}
WALL_COLORS = {"k": INK0, "G": GREY4, "g": GREY3, "W": BONE4, "T": BONE0, "t": BRASS0, "R": RED1,
               "r": RED0, "B": BLUE2, "b": BLUE1, "Y": BRASS3, "P": PURP0, "p": INK2}
WALL_COLORS_BY = {"purist": {"W": WHITE, "G": GREY5}, "frost": {"W": WHITE, "B": BLUE3, "b": BLUE2},
                  "mirror": {"B": BLUE1, "W": BLUE3}, "accountant": {"B": TEAL1, "T": BRASS1},
                  "hoarder": {"T": BRASS0, "t": INK2}, "gambler": {"B": BLUE2, "W": BONE4}}

FRAMES = {   # the fence around the plot: outer, rail, inner
    "yard": (INK0, GREY3, INK1), "mason": (INK0, BONE2, BONE0), "accountant": (INK0, BRASS1, INK1),
    "matador": (INK0, RED1, INK0), "purist": (INK0, WHITE, GREY4), "frost": (INK0, BLUE3, BLUE1),
    "hoarder": (INK0, BRASS2, BRASS0), "mirror": (INK0, BLUE3, PURP0), "gambler": (INK0, BRASS1, INK1),
    "collapse": (INK0, GREY3, INK1), "king": (INK0, PURP1, INK1),
}


def board_frame(style: str) -> Image.Image:
    outer, rail, inner = FRAMES[style]
    img = canvas(16, 16)
    rect(img, 0, 0, 15, 15, outer)
    rect(img, 1, 1, 14, 14, rail)
    rect(img, 2, 2, 13, 13, inner)
    rect(img, 3, 3, 12, 12, CLEAR)       # the middle stays open: the ground shows through
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px(img, x, y, BRASS3 if style != "purist" else GREY4)   # posts on the corners
    return img


def build_boards() -> None:
    for style in BOARDS:
        for v in range(4):
            save(ground(style, v), out("boards", style, f"ground_{v}.png"))
        wall = canvas(CELL, CELL)
        colors = dict(WALL_COLORS, **WALL_COLORS_BY.get(style, {}))
        rows = WALLS[style]
        plot(wall, 0, CELL - len(rows) - 1, rows, colors)
        save(wall, out("boards", style, "wall.png"))
        save(board_frame(style), out("boards", style, "frame.png"))
    # the scenes (Codex, snapped to the palette); a place may have only a scene, like the gravedigger
    folder = os.path.join(SRC, "bg")
    for name in sorted(os.listdir(folder)) if os.path.isdir(folder) else []:
        if name.endswith(".png"):
            style, bg = name[:-4], os.path.join(folder, name)
            img = Image.open(bg).convert("RGBA").resize((320, 180), Image.Resampling.NEAREST)
            snapped = canvas(320, 180)
            cache = {}
            for y in range(180):
                for x in range(320):
                    c = img.getpixel((x, y))[:3]
                    if c not in cache:
                        cache[c] = nearest(c)
                    snapped.putpixel((x, y), rgba(cache[c]))
            save(snapped, out("boards", style, "bg.png"))
    print("boards: done")


# ---- ui ----------------------------------------------------------------------------------------
# Nine-slice pictures: the game stretches the middle and keeps 4 px borders (see Panel.java).


def frame(size, fill, border, outer=INK0, light=None, shade=None) -> Image.Image:
    w, h = size
    img = canvas(w, h)
    rect(img, 0, 0, w - 1, h - 1, outer)
    rect(img, 1, 1, w - 2, h - 2, border)
    rect(img, 2, 2, w - 3, h - 3, fill)
    if light:
        rect(img, 2, 2, w - 3, 2, light)
    if shade:
        rect(img, 2, h - 3, w - 3, h - 3, shade)
    for x, y in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        px(img, x, y, CLEAR)
    return img


# A button is a carved tablet: a rounded slab with light on its top and left edge, a darker lip
# below it (its thickness), and a brass stud in each corner. Everything that is not flat colour
# sits in the 4 px borders, which the nine-slice keeps (top 4, right 4, bottom 5, left 4).
BUTTON = [
    "..kkkkkkkkkkkk..",
    ".kLLLLLLLLLLLLk.",
    "kLLLLLLLLLLLLLSk",
    "kLLsFFFFFFFFsFSk",
    "kLFFFFFFFFFFFFSk",
    "kLFFFFFFFFFFFFSk",
    "kLFFFFFFFFFFFFSk",
    "kLFFFFFFFFFFFFSk",
    "kLFFFFFFFFFFFFSk",
    "kLFFFFFFFFFFFFSk",
    "kLFFFFFFFFFFFFSk",
    "kLsFFFFFFFFFFsSk",
    "kSSSSSSSSSSSSSSk",
    "kDDDDDDDDDDDDDDk",
    ".kDDDDDDDDDDDDk.",
    "..kkkkkkkkkkkk..",
]
# Held down: the slab sinks onto its lip, so the lip is gone and a shadow falls along the top.
BUTTON_PRESSED = [
    "................",
    "..kkkkkkkkkkkk..",
    ".kDDDDDDDDDDDDk.",
    "kDSSSSSSSSSSSSSk",
    "kSFsFFFFFFFFsFFk",
    "kSFFFFFFFFFFFFFk",
    "kSFFFFFFFFFFFFFk",
    "kSFFFFFFFFFFFFFk",
    "kSFFFFFFFFFFFFFk",
    "kSFFFFFFFFFFFFFk",
    "kSFFFFFFFFFFFFFk",
    "kSFFFFFFFFFFFFFk",
    "kSsFFFFFFFFFFsFk",
    "kSFFFFFFFFFFFFFk",
    ".kFFFFFFFFFFFFk.",
    "..kkkkkkkkkkkk..",
]


def button(fill, light, shade, lip, stud=BRASS3, pressed=False) -> Image.Image:
    img = canvas(16, 16)
    plot(img, 0, 0, BUTTON_PRESSED if pressed else BUTTON,
         {"k": INK0, "L": light, "F": fill, "S": shade, "D": lip, "s": stud})
    return img


# A panel: a dark slab in a brass rim, bevelled (light on top and left), a dark inner line, and a
# brass rivet at each corner. Its borders are 4 px all round (Panel.java).
PANEL = [
    ".kkkkkkkkkkkkkk.",
    "kRYYYYYYYYYYYYRk",
    "kYrYYYYYYYYYYrbk",
    "kYYiiiiiiiiiibbk",
    "kYYiFFFFFFFFibbk",
    "kYYiFFFFFFFFibbk",
    "kYYiFFFFFFFFibbk",
    "kYYiFFFFFFFFibbk",
    "kYYiFFFFFFFFibbk",
    "kYYiFFFFFFFFibbk",
    "kYYiFFFFFFFFibbk",
    "kYYiFFFFFFFFibbk",
    "kYYiiiiiiiiiibbk",
    "kYrbbbbbbbbbbrbk",
    "kRbbbbbbbbbbbbRk",
    ".kkkkkkkkkkkkkk.",
]


def panel(fill, rim, rim_dark, rivet, rivet_dark, inner=INK0) -> Image.Image:
    img = canvas(16, 16)
    plot(img, 0, 0, PANEL, {"k": INK0, "Y": rim, "b": rim_dark, "R": rivet, "r": rivet_dark, "i": inner,
                            "F": fill})
    return img


def frame_panel() -> Image.Image:
    """The big panel: a bevelled brass rim three pixels wide, an inked groove inside it, and a
    riveted brass plate on each corner. 20 x 20 with 6 px borders (Panel.java)."""
    n = 20
    img = canvas(n, n, INK1)
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, n - 1, n - 1), outline=rgba(INK0))
    lit, mid, dark = (BRASS3, BRASS2, BRASS1), (BRASS2, BRASS2, BRASS1), (BRASS1, BRASS0, BRASS0)
    for ring in range(1, 4):
        a, b = ring, n - 1 - ring
        top_left = (lit, mid, dark)[ring - 1][0]
        bottom_right = (lit, mid, dark)[ring - 1][2] if ring == 3 else BRASS1 if ring == 1 else BRASS0
        d.line((a, a, b, a), fill=rgba(top_left))
        d.line((a, a, a, b), fill=rgba(top_left))
        d.line((a, b, b, b), fill=rgba(bottom_right))
        d.line((b, a, b, b), fill=rgba(bottom_right))
    d.rectangle((4, 4, n - 5, n - 5), outline=rgba(INK0))
    d.line((5, 5, n - 6, 5), fill=rgba(INK0))            # a shadow under the top rim
    for cx, cy in ((0, 0), (n - 6, 0), (0, n - 6), (n - 6, n - 6)):
        plot(img, cx, cy, [".kkkk.", "kYYYyk", "kYWYyk", "kYYybk", "kyybbk", ".kkkk."],
             {"k": INK0, "Y": BRASS3, "y": BRASS2, "b": BRASS1, "W": BRASS4})
    for x, y in ((0, 0), (n - 1, 0), (0, n - 1), (n - 1, n - 1)):
        img.putpixel((x, y), CLEAR)
    return img


RARITY = {"common": (GREY3, GREY4, GREY5), "uncommon": (TEAL1, TEAL4, MINT), "rare": (BLUE0, BLUE2, BLUE3),
          "epic": (PURP0, PURP1, WHITE), "relic": (RED0, RED2, RED3)}


def rarity_ring(dim, bright) -> Image.Image:
    """A 36 x 36 ring round a 32 x 32 icon slot: a thin rim with bright corner brackets."""
    img = canvas(36, 36)
    d = ImageDraw.Draw(img)
    d.rectangle((1, 1, 34, 34), outline=rgba(dim))
    for x, y, dx, dy in ((1, 1, 1, 1), (34, 1, -1, 1), (1, 34, 1, -1), (34, 34, -1, -1)):
        for i in range(5):
            px(img, x + dx * i, y, bright)
            px(img, x, y + dy * i, bright)
    return img


def build_ui() -> None:
    soul = canvas(10, 12)                # the currency: a soul, next to every amount
    plot(soul, 0, 0, ["....kk....", "...kWWk...", "...kWMk...", "..kWMMMk..", ".kWMMMMMk.", ".kMMMMMMk.",
                      "kMMkMMkMMk", "kMMkMMkMMk", "kMMMMMMMMk", ".kMMMMMMk.", "..kmmmmk..", "...kkkk..."],
         {"k": INK0, "W": WHITE, "M": MINT, "m": TEAL4})
    save(soul, out("ui", "soul.png"))
    # the padlock on a shop card: closed (held for the next visit) and open
    for name, rows in {"lock_closed": ["...kkkk...", "..kBbbBk..", ".kBk..kBk.", ".kbk..kbk.", ".kbk..kbk.",
                                       "kkkkkkkkkk", "kYYYYYYYYk", "kYYYkkYYYk", "kYYYkkYYYk", "kyyyykyyyk",
                                       "kyyyyyyyyk", "kkkkkkkkkk"],
                       "lock_open": ["...kkkk...", "..kBbbBk..", ".kBk..kBk.", ".kbk..kbk.", ".kbk......",
                                     "kkkkkkkkkk", "kGGGGGGGGk", "kGGGkkGGGk", "kGGGkkGGGk", "kggggkgggk",
                                     "kggggggggk", "kkkkkkkkkk"]}.items():
        lock = canvas(10, 12)
        plot(lock, 0, 0, rows, {"k": INK0, "B": BONE3, "b": BONE1, "Y": BRASS3, "y": BRASS1, "G": GREY4,
                                "g": GREY3})
        save(lock, out("ui", name + ".png"), always=True)
    save(frame_panel(), out("ui", "panel.png"), always=True)
    save(panel(INK0, INK2, INK1, GREY4, INK2), out("ui", "panel_dark.png"), always=True)
    save(frame((16, 16), INK2, BRASS2, light=GREY3), out("ui", "card.png"))
    save(frame((16, 16), INK2, BRASS4, light=GREY3), out("ui", "card_hover.png"))
    # a charm's rarity, at a glance: the card's rim and a ring round its slot take its colour
    # (common grey, uncommon green, rare blue, epic purple, a boss relic crimson); other cards stay brass
    for rarity, (dim, rim, bright) in RARITY.items():
        save(frame((16, 16), INK2, rim, light=GREY3), out("ui", f"card_{rarity}.png"), always=True)
        save(rarity_ring(dim, bright), out("ui", f"ring_{rarity}.png"), always=True)
    # a boss's seal on a grid cell: a wax seal with a bone rune, to be broken by a stone
    seal = canvas(20, 20)
    plot(seal, 3, 3, ["....kkkkkk....", "..kkRRRRRRkk..", ".kRRrrrrrrRRk.", ".kRrrBrrBrrRk.", "kRrrrBrrBrrrRk",
                      "kRrrrBBBBrrrRk", "kRrrrrBBrrrrRk", "kRrrrrBBrrrrRk", "kRrrrBrrBrrrRk", ".kRrrBrrBrrRk.",
                      ".kRRrrrrrrRRk.", "..kkRRRRRRkk..", "....kkkkkk...."],
         {"k": INK0, "R": RED2, "r": RED1, "B": BONE3})
    save(seal, out("ui", "seal.png"), always=True)
    # a boss's two tributes beside "TRIBUTE 1/2": a brass diamond, hollow until paid
    for name, fill, shine in (("tribute_open", INK1, INK2), ("tribute_paid", BRASS3, BRASS4)):
        mark = canvas(9, 9)
        plot(mark, 0, 0, ["....k....", "...kBk...", "..kBffk..", ".kBffffk.", "kBffffffk", ".kffffbk.",
                          "..kffbk..", "...kbk...", "....k...."],
             {"k": INK0, "B": shine, "f": fill, "b": BRASS1 if name == "tribute_paid" else INK0})
        save(mark, out("ui", name + ".png"), always=True)
    # the cell a boss's next move takes: red hatching and a dashed red rim, unlike the brass
    # corner brackets of an open end
    threat = canvas(20, 20)
    for y in range(20):
        for x in range(20):
            edge = x in (0, 19) or y in (0, 19)
            if edge and (x + y) % 4 < 2:
                px(threat, x, y, RED3)
            elif not edge and (x + y) % 5 == 0:
                px(threat, x, y, RED2 + (150,) if len(RED2) == 3 else RED2)
    save(threat, out("ui", "threat.png"), always=True)
    # fill, light edge, shaded edge, lip; hover lifts every shade a step
    variants = {
        "button": (RED2, RED3, RED1, RED0), "button_hover": (RED3, BONE4, RED2, RED0),
        "button_green": (TEAL3, TEAL4, TEAL2, TEAL1), "button_green_hover": (TEAL4, MINT, TEAL3, TEAL1),
        "button_blue": (BLUE1, BLUE2, BLUE0, INK1), "button_blue_hover": (BLUE2, BLUE3, BLUE1, BLUE0),
    }
    for name, colors in variants.items():
        save(button(*colors), out("ui", name + ".png"), always=True)
        if not name.endswith("_hover"):
            save(button(*colors, pressed=True), out("ui", name + "_pressed.png"), always=True)
    save(button(INK2, GREY3, INK1, INK0, stud=GREY3), out("ui", "button_disabled.png"), always=True)
    for name, (fill, light) in {"chip_points": (BLUE1, BLUE2), "chip_mult": (RED1, RED2),
                                "chip_souls": (TEAL3, TEAL4), "chip_score": (BRASS1, BRASS2)}.items():
        save(frame((12, 12), fill, light), out("ui", name + ".png"))

    img = canvas(36, 36)                 # an empty slot for an icon
    rect(img, 1, 1, 34, 34, INK0)
    for i in range(2, 34, 2):
        for x, y in ((i, 1), (i, 34), (1, i), (34, i)):
            px(img, x, y, INK2)
    save(img, out("ui", "slot.png"))
    img = canvas(32, 32)                 # placeholder for an icon that has no picture yet
    rect(img, 4, 4, 27, 27, INK2)
    rect(img, 5, 5, 26, 26, GREY3)
    plot(img, 13, 12, [".www.", "w...w", "....w", "...w.", "..w..", "..w..", ".....", "..w.."], {"w": BONE4})
    outline(img)
    save(img, out("ui", "unknown.png"))
    img = canvas(36, 36)                 # selection frame around a slot
    for x, y, dx, dy in ((0, 0, 1, 1), (35, 0, -1, 1), (0, 35, 1, -1), (35, 35, -1, -1)):
        for i in range(6):
            px(img, x + dx * i, y, BRASS4)
            px(img, x, y + dy * i, BRASS4)
    save(img, out("ui", "select.png"))
    img = canvas(3, 3)                   # a spark: tinted by the game
    plot(img, 0, 0, [".w.", "www", ".w."], {"w": WHITE})
    save(img, out("ui", "spark.png"))
    save(canvas(4, 4, WHITE), out("ui", "white.png"))
    # a soft dark strip behind text over a busy scene: ink, more see-through towards the edges, in
    # hard steps (nine-slice, 4 px borders)
    img = Image.new("RGBA", (12, 12), CLEAR)
    for ring, alpha in enumerate((50, 90, 120, 140, 150, 150)):
        ImageDraw.Draw(img).rectangle((ring, ring, 11 - ring, 11 - ring), fill=rgba(INK0, alpha))
    for x, y in ((0, 0), (11, 0), (0, 11), (11, 11)):
        img.putpixel((x, y), CLEAR)
    save(img, out("ui", "shade.png"), always=True)
    save(canvas(112, 72), out("ui", "fire_canvas.png"))   # empty: the soul fire shader paints it
    save(canvas(4, 4, TEAL1), out("ui", "screen.png"))
    print("ui: done")


# ---- logo --------------------------------------------------------------------------------------


def build_logo() -> None:
    """BONEYARD in the Jersey 10 pixel font, exactly on its pixel grid, each font pixel 4 x 4."""
    path = os.path.join(PIXEL, "Jersey10-Regular.ttf")
    scale = 4                            # stage pixels per font pixel
    f = ImageFont.truetype(path, 1400)   # 75 font units = 1 font pixel at this size
    text = "BONEYARD"
    probe = ImageDraw.Draw(Image.new("L", (1, 1)))
    l, t, r, b = probe.textbbox((0, 0), text, font=f)
    big = Image.new("L", (r - l + 150, b - t + 150), 0)
    ImageDraw.Draw(big).text((75 - l, 75 - t), text, font=f, fill=255)
    w, h = big.width // 75, big.height // 75
    small = Image.new("L", (w, h))
    for y in range(h):
        for x in range(w):
            small.putpixel((x, y), 255 if big.getpixel((x * 75 + 37, y * 75 + 37)) > 127 else 0)
    mask = small.resize((w * scale, h * scale), Image.Resampling.NEAREST)
    W, H = mask.width + 8, mask.height + 10
    W, H = W + W % 2, H + H % 2          # even sizes keep the picture on whole pixels when centred
    logo = canvas(W, H)
    bands = [BRASS4, BRASS4, BRASS3, BRASS3, BRASS2, BRASS2, BRASS1]
    m = mask.load()
    top = min((y for y in range(mask.height) for x in range(mask.width) if m[x, y]), default=0)
    bottom = max((y for y in range(mask.height) for x in range(mask.width) if m[x, y]), default=1)
    for y in range(mask.height):
        for x in range(mask.width):
            if m[x, y]:
                band = bands[min(len(bands) - 1, (y - top) * len(bands) // (bottom - top + 1))]
                logo.putpixel((x + 4, y + 3), rgba(band))
                if y > 0 and not m[x, y - 1]:
                    logo.putpixel((x + 4, y + 3), rgba(BONE4))
    shadow = canvas(W, H)
    for y in range(mask.height):
        for x in range(mask.width):
            if m[x, y]:
                for dy in range(1, 4):
                    shadow.putpixel((x + 4, y + 3 + dy), rgba(BRASS0))
    shadow.alpha_composite(logo)
    outline(shadow, INK0)
    outline(shadow, INK0)
    save(shadow, out("ui", "logo.png"), always=True)
    print("logo: done", shadow.size)


# ---- icons -------------------------------------------------------------------------------------
# House rules and tools are 32 x 32, boss portraits 64 x 64.
# Source: art/pixel/src (pixel art drawn on a grid and enlarged), snapped back to its grid. An icon
# without a source shows as the "unknown" icon in the game.

ICONS = {"rules": 32, "tools": 32, "bosses": 64, "events": 64, "badges": 32}


def snap(img: Image.Image, n: int) -> Image.Image:
    """Turns an enlarged pixel-art picture back into n x n pixels on the palette."""
    img = img.convert("RGBA")
    block = img.width / n
    result = canvas(n, n)
    for y in range(n):
        for x in range(n):
            # the most common colour in the middle of the block
            counts = {}
            for sy in range(3):
                for sx in range(3):
                    p = img.getpixel((int((x + 0.3 + sx * 0.2) * block), int((y + 0.3 + sy * 0.2) * block)))
                    if p[3] < 128 or (p[0] > 200 and p[2] > 200 and p[1] < 90):  # transparent or magenta
                        key = None
                    else:
                        key = nearest(p[:3])
                    counts[key] = counts.get(key, 0) + 1
            best = max(counts, key=counts.get)
            if best is not None:
                result.putpixel((x, y), rgba(best))
    return result


def defringe(img: Image.Image) -> Image.Image:
    """Clears purple pixels at the edge of a picture: what is left of the magenta background."""
    w, h = img.size
    for _ in range(3):
        px = img.load()
        fringe = [(x, y) for y in range(h) for x in range(w)
                  if px[x, y][3] and px[x, y][:3] in (PURP0, PURP1)
                  and any(not (0 <= x + dx < w and 0 <= y + dy < h) or px[x + dx, y + dy][3] == 0
                          for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        if not fringe:
            break
        for x, y in fringe:
            img.putpixel((x, y), CLEAR)
    return img


def build_icons() -> None:
    for group, n in ICONS.items():
        folder = os.path.join(SRC, group)
        names = sorted(f[:-4] for f in os.listdir(folder) if f.endswith(".png")) if os.path.isdir(folder) else []
        written = 0
        for name in names:
            img = snap(Image.open(os.path.join(folder, name + ".png")), n)
            if group in ("events", "badges"):
                img = defringe(img)
            if group not in ("bosses", "events"):
                img = outline(img)
            written += save(img, out(group, name + ".png"))
        print(f"{group}: {written} written of {len(names)}")


def build_npc() -> None:
    """Portraits of the characters who talk to the player (64 x 64, from art/pixel/src/npc)."""
    folder = os.path.join(SRC, "npc")
    for name in sorted(os.listdir(folder)) if os.path.isdir(folder) else []:
        if name.endswith(".png"):
            img = Image.open(os.path.join(folder, name)).convert("RGBA").resize((64, 64), Image.Resampling.NEAREST)
            snapped = canvas(64, 64)
            for y in range(64):
                for x in range(64):
                    c = img.getpixel((x, y))
                    if c[3] >= 128:
                        snapped.putpixel((x, y), rgba(nearest(c[:3])))
            save(snapped, out("npc", name))
    print("npc: done")


GROUPS = {"stones": build_stones, "cells": build_cells, "boards": build_boards, "npc": build_npc, "ui": build_ui, "logo": build_logo,
          "icons": build_icons}

if __name__ == "__main__":
    wanted = [a for a in sys.argv[1:] if not a.startswith("--")] or list(GROUPS)
    for g in wanted:
        GROUPS[g]()
