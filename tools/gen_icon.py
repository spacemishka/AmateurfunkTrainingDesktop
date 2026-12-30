#!/usr/bin/env python3
"""Generate desktop app icons from the app's Radio brand palette.

Outputs 512px PNG (Linux packaging) and a multi-size ICO (Windows packaging)
into desktop/src/main/resources/icons/. Colors mirror ui/theme/Color.kt:
RadioNavy #0F1E36, RadioBlue #1E5BB0, RadioLightBlue #E8F1FC, CorrectGreen #2E7D32.

Usage: python tools/gen_icon.py   (requires Pillow)
"""
from PIL import Image, ImageDraw

NAVY = (15, 30, 54, 255)
BLUE = (30, 91, 176, 255)
LIGHT = (232, 241, 252, 255)
GREEN = (46, 125, 50, 255)
OUT = "desktop/src/main/resources/icons"


def draw(size: int) -> Image.Image:
    s = size / 512.0
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def w(px):
        return max(1, int(px * s))

    d.rounded_rectangle([0, 0, size - 1, size - 1], radius=int(110 * s), fill=NAVY)
    d.rounded_rectangle(
        [w(10), w(10), size - w(11), size - w(11)],
        radius=int(100 * s), outline=BLUE, width=w(10),
    )

    cx, top, base = int(256 * s), int(118 * s), int(386 * s)
    for r in (60, 108, 156):
        d.arc([cx - w(r), top - w(r), cx + w(r), top + w(r)],
              start=200, end=340, fill=BLUE if r == 156 else LIGHT, width=w(13))
    d.line([(cx, top), (cx, base)], fill=LIGHT, width=w(16))
    d.ellipse([cx - w(17), top - w(17), cx + w(17), top + w(17)], fill=LIGHT)
    d.line([(w(152), base), (w(360), base)], fill=LIGHT, width=w(16))

    y = int(450 * s)
    for x0, x1 in ((152, 250), (272, 300), (322, 420)):
        d.rounded_rectangle([w(x0), y, w(x1), y + w(26)], radius=w(13), fill=GREEN)
    return img


def main():
    base = draw(1024).resize((512, 512), Image.LANCZOS)
    base.save(f"{OUT}/app_icon.png")
    base.save(f"{OUT}/app_icon_512.png")
    base.save(f"{OUT}/app_icon.ico",
              sizes=[(x, x) for x in (256, 128, 64, 48, 32, 16)])
    print(f"wrote {OUT}/app_icon.png, app_icon_512.png, app_icon.ico")


if __name__ == "__main__":
    main()
