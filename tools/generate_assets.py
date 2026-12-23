"""Generates the Kelegram launcher icon and the chat wallpaper patterns."""
import math
import random
from PIL import Image, ImageDraw, ImageFilter

ROOT = "/workspace/project/Kelegram"
RES = f"{ROOT}/app/src/main/res"

PINK = (255, 106, 145)
PURPLE = (170, 128, 255)
BLUE = (64, 150, 255)

# Telegram send glyph in a 24x24 viewport, scaled into a 1024 canvas.
GLYPH = [(2.01, 21), (23, 12), (2.01, 3), (2, 10), (17, 12), (2, 14)]


def rotate(points, degrees, cx, cy):
    rad = math.radians(degrees)
    cos, sin = math.cos(rad), math.sin(rad)
    return [
        (cx + (x - cx) * cos - (y - cy) * sin, cy + (x - cx) * sin + (y - cy) * cos)
        for x, y in points
    ]


def scale(points, size, margin=0.06, rotation=-10):
    xs = [p[0] for p in points]
    ys = [p[1] for p in points]
    span = max(max(xs) - min(xs), max(ys) - min(ys))
    usable = size * (1 - 2 * margin)
    factor = usable / span
    cx = (max(xs) + min(xs)) / 2
    cy = (max(ys) + min(ys)) / 2
    scaled = [((x - cx) * factor + size / 2, (y - cy) * factor + size / 2) for x, y in points]
    return rotate(scaled, rotation, size / 2, size / 2)


def gradient(size, horizontal=True):
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            t = (x / (size - 1)) * 0.55 + (y / (size - 1)) * 0.45
            if t < 0.5:
                k = t / 0.5
                c = tuple(int(PINK[i] + (PURPLE[i] - PINK[i]) * k) for i in range(3))
            else:
                k = (t - 0.5) / 0.5
                c = tuple(int(PURPLE[i] + (BLUE[i] - PURPLE[i]) * k) for i in range(3))
            px[x, y] = c
    return img


def stroke_mask(size, points, width):
    mask = Image.new("L", (size, size), 0)
    draw = ImageDraw.Draw(mask)
    draw.line(points + [points[0]], fill=255, width=width, joint="curve")
    for p in points:
        r = width / 2
        draw.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=255)
    return mask


def telegram_gradient(size):
    """Diagonal Telegram blue used by the launcher background."""
    top = (58, 176, 228)
    bottom = (28, 143, 192)
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            t = (y / (size - 1)) * 0.72 + (x / (size - 1)) * 0.28
            px[x, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
    return img


def plane_mask(size, margin, rotation=-19):
    points = scale(GLYPH, size, margin, rotation=rotation)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).polygon(points, fill=255)
    return mask


def render_icon(size=1024, margin=0.22, with_background=True, rounded=True):
    """White paper plane on the Telegram blue gradient, matching the app accent."""
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))

    if with_background:
        background = telegram_gradient(size).convert("RGBA")
        shape = Image.new("L", (size, size), 0)
        radius = int(size * 0.22) if rounded else 0
        ImageDraw.Draw(shape).rounded_rectangle(
            [0, 0, size - 1, size - 1], radius=radius, fill=255
        )
        canvas.paste(background, (0, 0), shape)

    mask = plane_mask(size, margin)

    shadow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    shadow.paste(
        (0, 0, 0, 70),
        (0, 0),
        mask.filter(ImageFilter.GaussianBlur(size * 0.018)),
    )
    canvas.alpha_composite(shadow)

    plane = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    plane.paste((255, 255, 255, 255), (0, 0), mask)
    canvas.alpha_composite(plane)
    return canvas


def write_launcher_icons():
    master = render_icon(1024)
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, px in densities.items():
        folder = f"{RES}/mipmap-{name}"
        import os
        os.makedirs(folder, exist_ok=True)
        icon = master.resize((px, px), Image.LANCZOS)
        icon.save(f"{folder}/ic_launcher.png")
        round_master = render_icon(1024, rounded=False).resize((px, px), Image.LANCZOS)
        mask = Image.new("L", (px, px), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, px - 1, px - 1], fill=255)
        round_master.putalpha(mask)
        round_master.save(f"{folder}/ic_launcher_round.png")

    # Adaptive icon layers: 432dp canvas with the glyph inside the 66% safe zone.
    foreground = render_icon(864, margin=0.26, with_background=False)
    import os
    os.makedirs(f"{RES}/drawable-nodpi", exist_ok=True)
    foreground.save(f"{RES}/drawable-nodpi/ic_launcher_foreground.png")

    monochrome = Image.new("RGBA", (864, 864), (0, 0, 0, 0))
    monochrome.paste((0, 0, 0, 255), (0, 0), plane_mask(864, 0.26))
    monochrome.save(f"{RES}/drawable-nodpi/ic_launcher_monochrome.png")

    os.makedirs(f"{ROOT}/docs", exist_ok=True)
    master.resize((512, 512), Image.LANCZOS).save(f"{ROOT}/docs/app-icon-512.png")
    print("launcher icons written")


def doodle(draw, x, y, s, color, kind):
    if kind == 0:  # paper plane
        pts = [(x, y + s * 0.8), (x + s, y), (x, y), (x, y + s * 0.35), (x + s * 0.7, y + s * 0.42)]
        draw.line(pts + [pts[0]], fill=color, width=2, joint="curve")
    elif kind == 1:  # heart
        r = s * 0.3
        draw.arc([x, y, x + s * 0.55, y + s * 0.55], 150, 360, fill=color, width=2)
        draw.arc([x + s * 0.45, y, x + s, y + s * 0.55], 180, 390, fill=color, width=2)
        draw.line([(x + s * 0.06, y + s * 0.3), (x + s * 0.5, y + s * 0.85)], fill=color, width=2)
        draw.line([(x + s * 0.94, y + s * 0.3), (x + s * 0.5, y + s * 0.85)], fill=color, width=2)
    elif kind == 2:  # star
        pts = []
        for i in range(10):
            ang = -math.pi / 2 + i * math.pi / 5
            rad = s * (0.5 if i % 2 == 0 else 0.2)
            pts.append((x + s / 2 + rad * math.cos(ang), y + s / 2 + rad * math.sin(ang)))
        draw.line(pts + [pts[0]], fill=color, width=2, joint="curve")
    elif kind == 3:  # speech bubble
        draw.rounded_rectangle([x, y, x + s, y + s * 0.7], radius=s * 0.2, outline=color, width=2)
        draw.polygon([(x + s * 0.3, y + s * 0.7), (x + s * 0.5, y + s * 0.7), (x + s * 0.28, y + s)], fill=color)
    elif kind == 4:  # lightning
        draw.line([(x + s * 0.55, y), (x + s * 0.2, y + s * 0.55), (x + s * 0.5, y + s * 0.55),
                   (x + s * 0.35, y + s)], fill=color, width=2, joint="curve")
    elif kind == 5:  # music note
        draw.ellipse([x, y + s * 0.6, x + s * 0.3, y + s * 0.9], outline=color, width=2)
        draw.line([(x + s * 0.3, y + s * 0.75), (x + s * 0.3, y), (x + s * 0.8, y + s * 0.12)],
                  fill=color, width=2)
    else:  # leaf
        draw.arc([x, y, x + s, y + s], 0, 180, fill=color, width=2)
        draw.arc([x, y, x + s, y + s], 180, 360, fill=color, width=2)
        draw.line([(x + s * 0.5, y), (x + s * 0.5, y + s)], fill=color, width=2)


def write_pattern(name, color, alpha):
    tile = 384
    layer = Image.new("RGBA", (tile, tile), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    rng = random.Random(7)
    step = 96
    for gy in range(0, tile, step):
        for gx in range(0, tile, step):
            kind = rng.randrange(7)
            size = rng.choice([30, 34, 38])
            ox = gx + rng.randrange(0, step - size)
            oy = gy + rng.randrange(0, step - size)
            for dx in (-tile, 0, tile):
                for dy in (-tile, 0, tile):
                    doodle(draw, ox + dx, oy + dy, size, color + (alpha,), kind)
    layer.save(f"{RES}/drawable-nodpi/{name}.png")
    print("pattern", name)


if __name__ == "__main__":
    write_launcher_icons()
    write_pattern("chat_pattern_light", (0, 0, 0), 22)
    write_pattern("chat_pattern_dark", (255, 255, 255), 26)
