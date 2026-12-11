#!/usr/bin/env python3
"""Make a dancer's big-head medallion picker icon.

The house picker-icon spec, settled with the user 2026-12-11
(Xiuying's v4 icon, user-approved, is the reference):

  1. KEY: crop a square head-and-shoulders region out of the
     dancer's highest-resolution green-screen stance source and
     chroma-key the green away (green-dominance key with a soft
     ramp + despill — the same method that produced Xiuying's
     keyed portrait `xiuying_head_icon.png`). The keyed portrait
     is normalized to 640x640 RGBA.
  2. ICON: scale the keyed portrait to 560x560, place it at
     (40, 6) on a 640x640 transparent canvas, multiply its alpha
     by a circular mask (ellipse [85, 85, 555, 555], 1.2 px soft
     edge), and composite it over a warm glow: a filled ellipse
     [70, 70, 570, 570] in (255, 236, 190), one layer blurred
     64 px composited TWICE plus one layer blurred 30 px, all
     behind the portrait.

Reproduce check: running `icon` on Xiuying's keyed portrait
reproduces `xiuying_head_icon_v4.png` pixel-for-pixel.

Crop choice per dancer (square, from the measured figure bbox):
side ~= 0.380 * figure height, top edge ~= head top - 0.027 *
figure height, horizontally centered on the head zone's center.
That is exactly the framing of Xiuying's approved crop
(337, 110)-(977, 750) on her 1296x1952 stance webp (figure
height 1684). Adjust per dancer if the eyeball check shows hair
ornaments clipped by the circle — the disc visible in the final
icon is, in keyed-portrait coordinates, center (320, 359),
radius ~269.

Per-dancer adjustments the eyeball gate may demand (both used
for Hannah, whose twin loop buns are wider than the disc at the
standard framing and whose between-buns backdrop gap lands
inside the disc):
  * a wider crop (smaller k = 640/crop side) so wide hair
    ornaments fit inside the circle, and
  * `--clean-bg`: after keying, force alpha 0 on pixels that
    belong to the connected background (flood fill from the
    crop borders through green-dominant pixels, d > 10). The
    plain ramp leaves semi-transparent greenish residue in
    backdrop areas enclosed by hair; over the bright glow that
    residue reads as a sage smudge. Enclosed backdrop (bun-loop
    holes) and figure edges keep the plain ramp. Xiuying's
    reference files are made WITHOUT this flag and must stay
    pixel-identical to the approved ones — do not re-key her.

Usage (run from anywhere; paths are explicit):
    python3 tools/make_head_icon.py measure SRC.png
    python3 tools/make_head_icon.py key --src SRC.png \
        --crop 248,6,1048,806 --clean-bg \
        --out dancers/redo-v2/icons/hannah_keyed.png
    python3 tools/make_head_icon.py icon --keyed KEYED.png \
        --out dancers/redo-v2/icons/hannah_head_icon.png
    python3 tools/make_head_icon.py preview --icon ICON.png \
        --out /tmp/preview.png     # composite on the app navy

Final icons live together in dancers/redo-v2/icons/.
"""
import argparse

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

CANVAS = 640
PORTRAIT_SIZE = 560
PORTRAIT_AT = (40, 6)
MASK_ELLIPSE = (85, 85, 555, 555)
MASK_SOFTEN_PX = 1.2
GLOW_ELLIPSE = (70, 70, 570, 570)
GLOW_RGB = (255, 236, 190)
APP_NAVY = (13, 27, 62, 255)


def green_mask(arr):
    """Boolean figure mask: everything that is not key green."""
    a = arr.astype(int)
    return ~((a[:, :, 1] > 100)
             & (a[:, :, 1] - a[:, :, 0] > 40)
             & (a[:, :, 1] - a[:, :, 2] > 40))


def measure(path):
    im = Image.open(path).convert("RGB")
    mask = green_mask(np.asarray(im))
    ys, xs = np.where(mask)
    top, bottom = ys.min(), ys.max()
    height = bottom - top
    head_bot = top + int(0.30 * height)
    hmask = mask[top:head_bot, :]
    hys, hxs = np.where(hmask)
    head_cx = (hxs.min() + hxs.max()) // 2
    side = round(0.380 * height)
    x0 = int(head_cx - side / 2)
    y0 = int(top - round(0.027 * height))
    print(f"{path}: size={im.size}")
    print(f"  figure bbox: x {xs.min()}..{xs.max()}  y {top}..{bottom}"
          f"  (height {height})")
    print(f"  head zone:   x {hxs.min()}..{hxs.max()}  y "
          f"{top + hys.min()}..{top + hys.max()}  cx={head_cx}")
    print(f"  suggested crop: {x0},{y0},{x0 + side},{y0 + side}"
          f"  (side {side})")


def key(src_path, crop, out_path, clean_bg=False):
    """Crop the square, resize to 640x640, green-dominance key."""
    im = Image.open(src_path).convert("RGB")
    if crop is not None:
        im = im.crop(crop)
    if im.size != (CANVAS, CANVAS):
        im = im.resize((CANVAS, CANVAS), Image.LANCZOS)
    a = np.asarray(im).astype(np.float32)
    r, g, b = a[:, :, 0], a[:, :, 1], a[:, :, 2]
    d = g - np.maximum(r, b)
    alpha = np.clip((70 - d) / 55.0, 0, 1)
    spill = np.clip((d - 15) / 55.0, 0, 1)
    g2 = g - spill * np.maximum(0, g - np.maximum(r, b)) * 0.9
    if clean_bg:
        # Connected-background cleanup: label the green-dominant
        # (d > 10) regions; any region touching the crop border
        # is backdrop, and its keyed alpha is forced to 0. See
        # the module docstring for why this exists (Hannah).
        from scipy import ndimage
        labels, _ = ndimage.label(d > 10)
        border = set(np.unique(np.concatenate([
            labels[0, :], labels[-1, :], labels[:, 0], labels[:, -1]])))
        border.discard(0)
        if border:
            alpha[np.isin(labels, list(border))] = 0
    out = np.dstack([r, g2, b, alpha * 255]).astype(np.uint8)
    Image.fromarray(out, "RGBA").save(out_path)
    print(f"keyed portrait -> {out_path}")


def icon(keyed_path, out_path):
    """Apply the medallion + glow recipe to a 640x640 keyed portrait."""
    head = Image.open(keyed_path).convert("RGBA")
    if head.size != (CANVAS, CANVAS):
        head = head.resize((CANVAS, CANVAS), Image.LANCZOS)
    portrait = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    portrait.alpha_composite(
        head.resize((PORTRAIT_SIZE, PORTRAIT_SIZE), Image.LANCZOS),
        PORTRAIT_AT)
    mask = Image.new("L", (CANVAS, CANVAS), 0)
    ImageDraw.Draw(mask).ellipse(MASK_ELLIPSE, fill=255)
    mask = mask.filter(ImageFilter.GaussianBlur(MASK_SOFTEN_PX))
    pa = np.asarray(portrait).astype(np.float32)
    pa[:, :, 3] = pa[:, :, 3] * (np.asarray(mask).astype(np.float32) / 255.0)
    portrait = Image.fromarray(pa.astype(np.uint8), "RGBA")

    glow = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse(GLOW_ELLIPSE, fill=GLOW_RGB + (255,))
    out = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    glow_wide = glow.filter(ImageFilter.GaussianBlur(64))
    out.alpha_composite(glow_wide)
    out.alpha_composite(glow_wide)
    out.alpha_composite(glow.filter(ImageFilter.GaussianBlur(30)))
    out.alpha_composite(portrait)
    out.save(out_path)
    print(f"medallion icon -> {out_path}")


def preview(icon_path, out_path):
    bg = Image.new("RGBA", (CANVAS, CANVAS), APP_NAVY)
    bg.alpha_composite(Image.open(icon_path).convert("RGBA"))
    bg.convert("RGB").save(out_path)
    print(f"preview -> {out_path}")


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    sub = ap.add_subparsers(dest="cmd", required=True)
    p = sub.add_parser("measure")
    p.add_argument("src")
    p = sub.add_parser("key")
    p.add_argument("--src", required=True)
    p.add_argument("--crop", help="x0,y0,x1,y1 in source pixels")
    p.add_argument("--clean-bg", action="store_true",
                   help="force alpha 0 on connected background")
    p.add_argument("--out", required=True)
    p = sub.add_parser("icon")
    p.add_argument("--keyed", required=True)
    p.add_argument("--out", required=True)
    p = sub.add_parser("preview")
    p.add_argument("--icon", required=True)
    p.add_argument("--out", required=True)
    args = ap.parse_args()

    if args.cmd == "measure":
        measure(args.src)
    elif args.cmd == "key":
        crop = (tuple(int(v) for v in args.crop.split(","))
                if args.crop else None)
        key(args.src, crop, args.out, clean_bg=args.clean_bg)
    elif args.cmd == "icon":
        icon(args.keyed, args.out)
    elif args.cmd == "preview":
        preview(args.icon, args.out)


if __name__ == "__main__":
    main()
