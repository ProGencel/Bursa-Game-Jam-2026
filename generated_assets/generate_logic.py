from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent
SIZE = 32
ZOOM = 8
PALETTE = {
    'o': '#241a26', 'd': '#592132', 'r': '#a13549', 'h': '#d9545a',
    'l': '#f27d71', 's': '#b97767', 'f': '#efb491', 'p': '#ffd3a6',
    'b': '#373047', 'g': '#554560', 't': '#76617a', 'w': '#c9a48e',
}

# Head cels share the same anchor. Each dot is one transparent pixel.
HEADS = {
    'down': """
.....oooooooo.....
...oodhhhhhhdoo...
..odhhhhllhhhddo..
.odhhllhhhhhhhrdo.
.odhhdrrrrrrdhhdo.
odhhdoooodooodhhdo
odhrdosfffffsodrdo
odrrosffpfffsodrdo
odrrosfoffofsodrdo
.odrrosffffffodrdo
.odhrdosfffsodrdo.
..odhrdoooodrrdo..
...oodrrrrrrdoo...
.....oooooooo.....
""",
    'up': """
.....oooooooo.....
...oodhhhhhhdoo...
..odhhlllhlhhddo..
.odhhllhhhrhhhrdo.
.odhhlhhhhrrrrhdo.
odhhhhhhhhrrrrrhdo
odhhhhhhhrhrrrrrdo
odhhhhhhhrrrrrrrdo
odrhhhhhhrrrrrrrdo
.odrhhhhrrrrrrrrdo
.odrrhhrrrrrrddo..
..odrrrrrrrdddoo..
...oodddrddooo....
.....ooooooo......
""",
    'right': """
....oooooooo......
..oodhhhhhhdoo....
.odhhhllhhhhrdo...
.odhhllhhhhhhddo..
odhhhhhrrrrhdhdo..
odhhhhhrrrrhdodo..
odhhrhrrrrhdoffo..
odrrrrrrrrhdofpso.
odrrrrrrrhdofoso..
.odrrrrrrhdofsfo..
.odrrrrrrhdofso...
..odrrrrrrhdooo...
...oodrrrrddoo....
.....oooooooo.....
""",
}

TORSOS = {
    'down': """
..oooooooooo..
.odhhhrrhhrdo.
odhrrohrorrhdo
odhrrohrorrhdo
odhhrrrrrrrhdo
odhhrrddrrrhdo
odhrdrrrrdrrdo
odrrdrrrrdrrdo
.odrrrrrrrrdo.
..ooddddddood.
...oooooooo...
""",
    'up': """
..oooooooooo..
.odrrddddrrdo.
odrddrrrrddrdo
odrhrrrrrrhrdo
odrhrrrrrrhrdo
odrhrrrrrrhrdo
odrrhhrrhrrrdo
odrrrhddrrrrdo
.odrrrddrrrdo.
..ooddddddood.
...oooooooo...
""",
    'right': """
..oooooooo..
.odhhhrhrdo.
odhhrrrrhrdo
odhrdrrrhrdo
odhrdrrrhrdo
odrrrrrrhrdo
odrrrrrrhrdo
odrrdrrrhrdo
.odrrrrrddo.
..odddddoo..
...oooooo...
""",
}
SLEEVE = """
.ooo.
odrdo
odrdo
odrdo
oddoo
osfo.
.oo..
"""
BOOT = """
.oooo.
obgboo
obgboo
obgboo
obgbbo
obtbbo
.oooo.
"""
SIDE_BOOT = """
.oooo.
obgboo
obgboo
obgbbo
obgtbo
obgboo
obtbwo
.oooo.
"""
# Each walk row is (body bob, first foot dx/dy, second foot dx/dy,
# first sleeve dy, second sleeve dy). Four cels alternate contact and passing.
WALK = {
    'down': [(0, -1, 1, 0, -2, -1, 1), (-1, 0, 0, 0, -1, 0, 0),
             (0, 0, -2, 1, 1, 1, -1), (-1, 0, -1, 0, 0, 0, 0)],
    'up': [(0, 0, -2, 1, 1, 1, -1), (-1, 0, -1, 0, 0, 0, 0),
           (0, -1, 1, 0, -2, -1, 1), (-1, 0, 0, 0, -1, 0, 0)],
    'right': [(0, -4, 0, 4, 0, 1, 0), (-1, 1, -1, 0, 0, -1, 0),
              (0, 4, 0, -4, 0, 0, 1), (-1, 0, 0, 1, -1, 0, -1)],
}


def stamp(image, cel, x, y, shade=None, flip=False):
    for row, line in enumerate(cel.strip().splitlines()):
        for col, pixel in enumerate(line):
            if pixel == '.':
                continue
            token = shade.get(pixel, pixel) if shade else pixel
            px = x + (len(line) - 1 - col if flip else col)
            assert 0 <= px < SIZE and 0 <= y + row < SIZE
            image.putpixel((px, y + row), PALETTE_RGBA[token])


PALETTE_RGBA = {
    key: tuple(bytes.fromhex(color[1:])) + (255,) for key, color in PALETTE.items()
}


def render(direction, pose):
    image = Image.new('RGBA', (SIZE, SIZE))
    bob, ax, ay, bx, by, left_arm, right_arm = pose
    if direction == 'right':
        stamp(image, SIDE_BOOT, 13 + ax, 22 + ay, {'g': 'b', 't': 'g', 'w': 't'})
        stamp(image, SIDE_BOOT, 15 + bx, 22 + by)
        stamp(image, SLEEVE, 19, 16 + bob + left_arm, {'r': 'd', 'f': 's'})
        stamp(image, TORSOS[direction], 10, 13 + bob)
        near_x = 12 + (-1 if bx > 0 else 1 if bx < 0 else 0)
        stamp(image, SLEEVE, near_x, 17 + bob + right_arm)
    else:
        stamp(image, BOOT, 10 + ax, 23 + ay)
        stamp(image, BOOT, 16 + bx, 23 + by, flip=True)
        stamp(image, SLEEVE, 7, 16 + bob + left_arm)
        stamp(image, SLEEVE, 20, 16 + bob + right_arm, flip=True)
        stamp(image, TORSOS[direction], 9, 13 + bob)
    stamp(image, HEADS[direction], 7, 3 + bob)
    return image


def verify(path):
    with Image.open(path) as image:
        assert image.format == 'PNG' and image.mode == 'RGBA'
        assert image.size == (SIZE, SIZE)
        assert set(image.getchannel('A').get_flattened_data()) == {0, 255}
        assert set(image.get_flattened_data()) <= {*PALETTE_RGBA.values(), (0, 0, 0, 0)}
        return image.copy()


def main():
    cell = SIZE * ZOOM
    preview = Image.new('RGB', (cell * 5, (cell + 24) * 3), '#262534')
    draw = ImageDraw.Draw(preview)
    files = []
    for row, (direction, steps) in enumerate(WALK.items()):
        walk_bytes = set()
        for col, pose in enumerate([(0, 0, 0, 0, 0, 0, 0), *steps]):
            animation = 'idle' if col == 0 else 'walk'
            index = max(0, col - 1)
            path = OUT / f'logic_{animation}_{direction}_{index}.png'
            render(direction, pose).save(path)
            sprite = verify(path)
            files.append(path)
            if col:
                walk_bytes.add(sprite.tobytes())
            tile = Image.new('RGB', (SIZE, SIZE), '#38374a')
            checkers = ImageDraw.Draw(tile)
            for y in range(0, SIZE, 4):
                for x in range(0, SIZE, 4):
                    if (x // 4 + y // 4) % 2:
                        checkers.rectangle((x, y, x + 3, y + 3), fill='#454458')
            tile.paste(sprite, mask=sprite.getchannel('A'))
            y = row * (cell + 24)
            draw.text((col * cell + 10, y + 5),
                      f'{direction.upper()}  {animation.upper()} {index}', fill='#e9dfeb')
            preview.paste(tile.resize((cell, cell), Image.Resampling.NEAREST),
                          (col * cell, y + 24))
        assert len(walk_bytes) == 4

    preview_path = OUT / 'logic_preview_8x.png'
    preview.save(preview_path)
    with ZipFile(OUT / 'logic_sprites.zip', 'w') as archive:
        for path in files:
            archive.write(path, path.name)
    print(f'Validated {len(files)} PNGs and saved {preview.size} preview.')


if __name__ == '__main__':
    main()

