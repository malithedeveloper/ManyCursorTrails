"""Draws the mod's two textures from the pixel grids below: the particle sheet and the icon.

Run from the repository root:  python3 tools/make_assets.py
Needs Pillow. The PNGs are committed, so a normal build never runs this.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/manycursortrails"

# Particle sheet: 8x8 pictures in a 64x64 image, in the order of Options.SPRITES.
# The game multiplies them with a color, so they are white with two darker shades.
SHADES = {"#": 255, "+": 200, "-": 120}
SPRITES = {
    "Pixel": ["########"] * 8,
    "Spark": [
        "...++...",
        "...##...",
        "..+##+..",
        "+######+",
        "+######+",
        "..+##+..",
        "...##...",
        "...++...",
    ],
    "Star": [
        "...##...",
        "...##...",
        ".+####+.",
        "########",
        ".######.",
        ".##++##.",
        ".#+..+#.",
        "+#....#+",
    ],
    "Heart": [
        ".##..##.",
        "########",
        "########",
        "#######+",
        ".#####+.",
        "..###+..",
        "...#+...",
        "........",
    ],
    "Note": [
        "..######",
        "..#....#",
        "..#....#",
        "..#....#",
        ".##...##",
        "###..###",
        ".#+...#+",
        "........",
    ],
    "Flame": [
        "...+....",
        "...++...",
        "..+#+...",
        "..+##+..",
        ".+###++.",
        ".+####+.",
        ".++##++.",
        "..++++..",
    ],
    "Smoke": [
        "..####..",
        ".######.",
        "#######+",
        "######++",
        "######++",
        "#####++-",
        ".+++++-.",
        "..++--..",
    ],
    "Bubble": [
        "..####..",
        ".#....#.",
        "#..#...#",
        "#.#....#",
        "#......#",
        "#......+",
        ".#....+.",
        "..##++..",
    ],
    "Snowflake": [
        "...##...",
        ".#.##.#.",
        "..####..",
        "########",
        "########",
        "..####..",
        ".#.##.#.",
        "...##...",
    ],
    "Leaf": [
        ".....##.",
        "...####.",
        "..###+#.",
        ".###+##.",
        ".##+###.",
        ".#+###..",
        ".+###...",
        "-.......",
    ],
    "Gem": [
        "..####..",
        ".#++++#.",
        "#++##++#",
        "#+####+#",
        ".#+##+#.",
        "..#++#..",
        "...##...",
        "........",
    ],
    "Drop": [
        "...##...",
        "...##...",
        "..####..",
        "..####..",
        ".######.",
        ".#####+.",
        ".####++.",
        "..++++..",
    ],
    "Rune": [
        "#.#.....",
        "#.#.###.",
        "#.......",
        "#..##...",
        "....#..#",
        ".##....#",
        ".....#.#",
        ".###.#.#",
    ],
    "Ring": [
        "..####..",
        ".######.",
        "###..###",
        "##....##",
        "##....##",
        "###..##+",
        ".#####+.",
        "..##++..",
    ],
    "Crit": [
        "#+....+#",
        "+#+..+#+",
        ".+#++#+.",
        "..+##+..",
        "..+##+..",
        ".+#++#+.",
        "+#+..+#+",
        "#+....+#",
    ],
    "Slime": [
        "########",
        "#++++++#",
        "#+-++-+#",
        "#++++++#",
        "#++--++#",
        "#++++++#",
        "#++++++#",
        "########",
    ],
}
ORDER = ["Pixel", "Spark", "Star", "Heart", "Note", "Flame", "Smoke", "Bubble",
         "Snowflake", "Leaf", "Gem", "Drop", "Rune", "Ring", "Crit", "Slime"]


def sprite_sheet():
    sheet = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for index, name in enumerate(ORDER):
        rows = SPRITES[name]
        assert len(rows) == 8 and all(len(row) == 8 for row in rows), name
        for y, row in enumerate(rows):
            for x, cell in enumerate(row):
                if cell != ".":
                    shade = SHADES[cell]
                    sheet.putpixel((index % 8 * 8 + x, index // 8 * 8 + y), (shade, shade, shade, 255))
    return sheet


# Icon: a 32x32 pixel grid scaled up without smoothing, for the tooltip frame and the pointer.
ARROW = [
    "X..........",
    "XX.........",
    "XoX........",
    "XooX.......",
    "XoooX......",
    "XooooX.....",
    "XoooooX....",
    "XooooooX...",
    "XoooooooX..",
    "XooooooooX.",
    "XoooooXXXXX",
    "XooXooX....",
    "XoX.XooX...",
    "XX..XooX...",
    "X....XooX..",
    ".....XooX..",
    "......XX...",
]
# The trail is the one part that is not pixel art: it is drawn smooth, the way the mod draws its default
# ribbon in game. A cubic curve in icon pixels, from the tail to the pointer's tip, with the width at the tip.
TRAIL_CURVE = [(10.0, 27.0), (0.5, 23.0), (3.0, 8.0), (15.3, 7.6)]
TRAIL_WIDTH = 3.4
TRAIL_COLOR = (0xF2, 0xF2, 0xF2)
# Dark grey, lighter than black, so the pointer's black outline stands out from it.
BACKGROUND = (0x2A, 0x2A, 0x2A, 255)
ARROW_AT = (15, 7)


def icon():
    size = 32
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    put = image.putpixel
    # The shape of the game's tooltip: a panel with cut corners and a grey border that darkens downwards.
    for y in range(size):
        for x in range(size):
            corner = (x in (0, size - 1)) and (y in (0, size - 1))
            if not corner:
                put((x, y), BACKGROUND)
    for i in range(2, size - 2):
        t = (i - 2) / (size - 5)
        grey = round(0xB0 + (0x5A - 0xB0) * t)
        side = (grey, grey, grey, 255)
        put((1, i), side)
        put((size - 2, i), side)
        put((i, 1), (0xB0, 0xB0, 0xB0, 255))
        put((i, size - 2), (0x5A, 0x5A, 0x5A, 255))
    for y, row in enumerate(ARROW):
        for x, cell in enumerate(row):
            if cell == "X":
                put((ARROW_AT[0] + x, ARROW_AT[1] + y), (0, 0, 0, 255))
            elif cell == "o":
                put((ARROW_AT[0] + x, ARROW_AT[1] + y), (255, 255, 255, 255))
    return image


def trail(size, scale):
    """The ribbon on a transparent layer of size*scale pixels: it thins and fades towards the tail, as in game."""
    from PIL import ImageDraw
    layer = Image.new("RGBA", (size * scale, size * scale), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    (x0, y0), (x1, y1), (x2, y2), (x3, y3) = TRAIL_CURVE
    steps = 160
    points = []
    for n in range(steps + 1):
        t = n / steps
        a, b, c, d = (1 - t) ** 3, 3 * t * (1 - t) ** 2, 3 * t * t * (1 - t), t ** 3
        points.append((a * x0 + b * x1 + c * x2 + d * x3, a * y0 + b * y1 + c * y2 + d * y3))
    edges = []
    for n, (x, y) in enumerate(points):
        ax, ay = points[max(0, n - 1)]
        bx, by = points[min(steps, n + 1)]
        length = ((bx - ax) ** 2 + (by - ay) ** 2) ** 0.5
        nx, ny = -(by - ay) / length, (bx - ax) / length
        half = TRAIL_WIDTH / 2 * n / steps
        edges.append(((x + nx * half) * scale, (y + ny * half) * scale, (x - nx * half) * scale, (y - ny * half) * scale))
    for n in range(steps):
        lx0, ly0, rx0, ry0 = edges[n]
        lx1, ly1, rx1, ry1 = edges[n + 1]
        alpha = round(255 * (n + 0.5) / steps)
        draw.polygon([(lx0, ly0), (rx0, ry0), (rx1, ry1), (lx1, ly1)], fill=TRAIL_COLOR + (alpha,))
    return layer


def big_icon(pixels=512):
    """The pixel-art parts scaled up sharp, with the smooth trail between the frame and the pointer."""
    small = icon()
    frame = small.copy()
    pointer = Image.new("RGBA", small.size, (0, 0, 0, 0))
    for y, row in enumerate(ARROW):
        for x, cell in enumerate(row):
            if cell != ".":
                at = (ARROW_AT[0] + x, ARROW_AT[1] + y)
                pointer.putpixel(at, small.getpixel(at))
                frame.putpixel(at, BACKGROUND)
    scale = pixels // small.width
    result = frame.resize((pixels, pixels), Image.NEAREST)
    ribbon = trail(small.width, scale * 4).resize((pixels, pixels), Image.LANCZOS)
    result.alpha_composite(ribbon)
    result.alpha_composite(pointer.resize((pixels, pixels), Image.NEAREST))
    return result


# Banner: the icon next to the name in blocky letters, for the top of the CurseForge page.
GLYPHS = {
    "M": ["#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"],
    "A": [".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "N": ["#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"],
    "Y": ["#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."],
    "C": [".####", "#....", "#....", "#....", "#....", "#....", ".####"],
    "U": ["#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "R": ["####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"],
    "S": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "O": [".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
    "T": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."],
    "I": ["###", ".#.", ".#.", ".#.", ".#.", ".#.", "###"],
    "L": ["#....", "#....", "#....", "#....", "#....", "#....", "#####"],
    " ": ["..", "..", "..", "..", "..", "..", ".."],
}
# Top to bottom of each line: white running into grey, like the icon.
LETTER_TOP, LETTER_BOTTOM = (0xFF, 0xFF, 0xFF), (0x8C, 0x8C, 0x8C)


def word_cells(text):
    """The filled cells of a line of text, as (column, row), and its width in cells."""
    cells, x = [], 0
    for char in text:
        rows = GLYPHS[char]
        for y, row in enumerate(rows):
            for dx, cell in enumerate(row):
                if cell == "#":
                    cells.append((x + dx, y))
        x += len(rows[0]) + 1
    return cells, x - 1


def blocky(text, block):
    """A line of text built from small blocks, each shaded like a block texture, with a dark extruded side and a black outline."""
    cells, columns = word_cells(text)
    depth = max(2, block // 3)
    image = Image.new("RGBA", (columns * block + depth + 4, 7 * block + depth + 4), (0, 0, 0, 0))
    filled = set(cells)

    def color(row, shade):
        t = row / 6
        base = [round(a + (b - a) * t) for a, b in zip(LETTER_TOP, LETTER_BOTTOM)]
        return tuple(max(0, min(255, round(c * shade))) for c in base) + (255,)

    put = image.paste
    # Outline, then the extruded side, then the faces, so each layer covers the one before.
    for x, y in cells:
        put((0, 0, 0, 255), (x * block, y * block, x * block + block + depth + 4, y * block + block + depth + 4))
    for x, y in cells:
        put(color(y, 0.38), (x * block + 2 + depth, y * block + 2 + depth, x * block + 2 + depth + block, y * block + 2 + depth + block))
    for x, y in cells:
        left, top = x * block + 2, y * block + 2
        put(color(y, 1.0), (left, top, left + block, top + block))
        edge = max(1, block // 6)
        # Light on the top and left edges that face open air, dark on the bottom and right, as on block textures.
        if (x, y - 1) not in filled:
            put(color(y, 1.25), (left, top, left + block, top + edge))
        if (x - 1, y) not in filled:
            put(color(y, 1.15), (left, top, left + edge, top + block))
        if (x, y + 1) not in filled:
            put(color(y, 0.75), (left, top + block - edge, left + block, top + block))
        if (x + 1, y) not in filled:
            put(color(y, 0.82), (left + block - edge, top, left + block, top + block))
    # A faint seam between neighbouring blocks, so the letters read as built from blocks.
    seam = Image.new("RGBA", image.size, (0, 0, 0, 0))
    for x, y in cells:
        left, top = x * block + 2, y * block + 2
        if (x + 1, y) in filled:
            seam.paste((0, 0, 0, 46), (left + block - 1, top, left + block, top + block))
        if (x, y + 1) in filled:
            seam.paste((0, 0, 0, 46), (left, top + block - 1, left + block, top + block))
    image.alpha_composite(seam)
    return image


def banner():
    icon = big_icon(256)
    first, second = blocky("MANY CURSOR", 13), blocky("TRAILS", 19)
    gap = 36
    text_width = max(first.width, second.width)
    width = icon.width + gap + text_width + 16
    height = max(icon.height, first.height + 14 + second.height) + 16
    # Dark grey, so the banner reads the same on a light page as on a dark one.
    image = Image.new("RGBA", (width + 24, height + 24), (0x1E, 0x1E, 0x1E, 255))
    image.alpha_composite(icon, (20, 12 + (height - icon.height) // 2))
    left = 20 + icon.width + gap
    top = 12 + (height - first.height - 14 - second.height) // 2
    image.alpha_composite(first, (left, top))
    image.alpha_composite(second, (left, top + first.height + 14))
    return image


def main():
    (ASSETS / "textures").mkdir(parents=True, exist_ok=True)
    sprite_sheet().save(ASSETS / "textures/sprites.png")
    (ROOT / "docs").mkdir(exist_ok=True)
    big_icon().save(ASSETS / "icon.png")
    big_icon().save(ROOT / "docs/icon.png")
    banner().save(ROOT / "docs/banner.png")


if __name__ == "__main__":
    main()
