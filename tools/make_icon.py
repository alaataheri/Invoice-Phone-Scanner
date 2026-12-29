#!/usr/bin/env python3
"""تركيب أيقونة البرنامج من التصميم المعتمد (5 المحسّن):
- ملء الزوايا البيضاء خارج الشكل المستدير بامتداد البنفسجي (diffusion على
  مكوّنات الأبيض المتصلة بالحواف فقط، حتى لا تُمسّ بياضات الفاتورة والفقاعة).
- أيقونة تكيفية: خلفية تدرّج بنفسجي + أمامية داخل المنطقة الآمنة.
- أيقونات legacy لكل الكثافات + دائرية.
- معاينة مقنّعة دائرية ومستديرة في /tmp/icon-preview.png للفحص البصري.
"""
from PIL import Image, ImageDraw
import numpy as np
import os
from scipy import ndimage

ROOT = os.path.join(os.path.dirname(__file__), "..")
SRC = os.path.join(ROOT, "icon-designs",
                   "media-generation-invoice-scanner-icon-5-improve-0-"
                   "f12aaf30-a21e-45a2-b990-9b5b85dbb611.webp")
RES = os.path.join(ROOT, "app/src/main/res")

src = Image.open(SRC).convert("RGB")
im = src.resize((1024, 1024), Image.LANCZOS)
a = np.array(im).astype(np.float32)
white = a.sum(axis=2) > 720
labels, _ = ndimage.label(white)
border = set(np.unique(np.concatenate(
    [labels[0], labels[-1], labels[:, 0], labels[:, -1]]))) - {0}
mask = np.isin(labels, list(border))
a[mask] = [60, 0, 95]
for _ in range(600):
    avg = (np.roll(a, 1, 0) + np.roll(a, -1, 0)
           + np.roll(a, 1, 1) + np.roll(a, -1, 1)) / 4
    a[mask] = avg[mask]
filled = Image.fromarray(a.astype(np.uint8))
filled.save("/tmp/icon-filled.png")
print("corners", filled.getpixel((0, 0)), filled.getpixel((1023, 1023)))

S = 432
bg = np.zeros((S, S, 3), dtype=np.float32)
c1 = np.array([69, 1, 100.])
c2 = np.array([33, 0, 94.])
yy, xx = np.mgrid[0:S, 0:S]
t = (xx + yy) / (2 * S)
for k in range(3):
    bg[:, :, k] = c1[k] * (1 - t) + c2[k] * t
bgim = Image.fromarray(bg.astype(np.uint8)).convert("RGBA")

FG = 300  # داخل المنطقة الآمنة حتى لا تُقص الدائرتان
fg = filled.resize((FG, FG), Image.LANCZOS).convert("RGBA")
alpha = Image.new("L", (FG, FG), 0)
ImageDraw.Draw(alpha).rounded_rectangle(
    [0, 0, FG - 1, FG - 1], radius=int(FG * 0.12), fill=255)
fg.putalpha(alpha)
canvas = Image.new("RGBA", (S, S), (0, 0, 0, 0))
canvas.paste(fg, ((S - FG) // 2, (S - FG) // 2), fg)
os.makedirs(os.path.join(RES, "drawable-nodpi"), exist_ok=True)
bgim.save(os.path.join(RES, "drawable-nodpi/ic_launcher_background.png"))
canvas.save(os.path.join(RES, "drawable-nodpi/ic_launcher_foreground.png"))

for name, size in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                   ("xxhdpi", 144), ("xxxhdpi", 192)]:
    os.makedirs(os.path.join(RES, f"mipmap-{name}"), exist_ok=True)
    filled.resize((size, size), Image.LANCZOS).save(
        os.path.join(RES, f"mipmap-{name}/ic_launcher.png"))
    r = filled.resize((size, size), Image.LANCZOS).convert("RGBA")
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).ellipse([0, 0, size * 4 - 1, size * 4 - 1], fill=255)
    r.putalpha(m.resize((size, size), Image.LANCZOS))
    r.save(os.path.join(RES, f"mipmap-{name}/ic_launcher_round.png"))

comp = bgim.copy()
comp.alpha_composite(canvas)
prev = Image.new("RGBA", (S * 2 + 30, S), (220, 220, 220, 255))
for i, kind in enumerate(["circle", "squircle"]):
    m = Image.new("L", (S * 4, S * 4), 0)
    d = ImageDraw.Draw(m)
    if kind == "circle":
        d.ellipse([0, 0, S * 4 - 1, S * 4 - 1], fill=255)
    else:
        d.rounded_rectangle([0, 0, S * 4 - 1, S * 4 - 1],
                            radius=int(S * 4 * 0.22), fill=255)
    c = comp.copy()
    c.putalpha(m.resize((S, S), Image.LANCZOS))
    prev.alpha_composite(c, (i * (S + 30), 0))
prev.convert("RGB").save("/tmp/icon-preview.png")
print("done")
