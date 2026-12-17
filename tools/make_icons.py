"""Draws the app icon and writes every size. Needs: pip install cairocffi pillow. Keep in step with Logo in Art.kt."""
import math, pathlib
import cairocffi as cairo
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent

def color(h): return [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]

def draw(size, margin):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, size, size); c = cairo.Context(s)
    k = size * (1 - 2 * margin) / 100; c.translate(size * margin, size * margin); c.scale(k, k)
    r = 22.4
    for x, y, a in ((100 - r, r, -90), (100 - r, 100 - r, 0), (r, 100 - r, 90), (r, r, 180)): c.arc(x, y, r, math.radians(a), math.radians(a + 90))
    c.close_path(); c.set_source_rgb(1, 1, 1); c.fill()
    def noodle(h):
        c.move_to(36, 40); c.curve_to(54, 24, 60, 44, 54, 56); c.curve_to(47, 70, 62, 82, 81, 66)
        c.set_line_width(14); c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_source_rgb(*color(h)); c.stroke()
    c.arc(36, 40, 21, 0, 2 * math.pi); c.set_source_rgb(*color("4d9df7")); c.fill()
    noodle("f57ac0")
    c.arc(36, 40, 21, 0, 2 * math.pi); c.clip(); noodle("494bb9")
    return Image.frombuffer("RGBA", (size, size), bytes(s.get_data()), "raw", "BGRa", 0, 1)

(ROOT / "icons").mkdir(exist_ok=True)
draw(1024, 0.098).save(ROOT / "icons/icon.icns")
draw(256, 0.0).save(ROOT / "icons/icon.ico", sizes=[(n, n) for n in (16, 24, 32, 48, 64, 128, 256)])
res = ROOT / "composeApp/src/desktopMain/resources"; res.mkdir(parents=True, exist_ok=True)
draw(256, 0.0).save(res / "icon.png")
