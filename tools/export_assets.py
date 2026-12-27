"""Writes the app's sheet and mask images from drawing-wall/templates.py, plus the launcher art.
Run after changing templates.py:  python3 tools/export_assets.py
"""
import os, sys
import cv2, numpy as np
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "drawing-wall"))
import templates as T

A = os.path.join(ROOT, "app/src/main/assets"); R = os.path.join(ROOT, "app/src/main/res/drawable-nodpi")
for d in (A + "/sheets", A + "/masks", R): os.makedirs(d, exist_ok=True)
w, h = T.ART[2] // 2, T.ART[3] // 2
for k in T.KINDS:
    cv2.imwrite(f"{A}/sheets/{k}.png", cv2.cvtColor(T.page(k), cv2.COLOR_BGR2GRAY))
    cv2.imwrite(f"{A}/masks/{k}.png", cv2.resize(T.silhouette(k), (w, h), interpolation=cv2.INTER_AREA))

def put(img, kind, color, cx, base, size):
    m = T.silhouette(kind); art = np.full((*m.shape, 3), color, np.uint8); T.details(art, kind)
    x, y, bw, bh = cv2.boundingRect(m); s = size / bh
    sz = (int(bw * s), size)
    art = cv2.resize(art[y:y+bh, x:x+bw], sz, interpolation=cv2.INTER_AREA)
    a = cv2.resize(m[y:y+bh, x:x+bw], sz, interpolation=cv2.INTER_AREA)[..., None] / 255
    x0, y0 = cx - sz[0] // 2, base - size
    roi = img[y0:y0+size, x0:x0+sz[0]]; roi[:] = (roi * (1 - a) + art * a).astype(np.uint8)

def scene(w, h, ground):
    img = np.full((h, w, 3), (181, 143, 63), np.uint8); img[int(h * ground):] = (249, 246, 238); return img
b = scene(640, 360, .74)
put(b, "dino", (110, 190, 110), 150, 320, 180); put(b, "bunny", (190, 140, 240), 345, 325, 150); put(b, "penguin", (200, 150, 90), 520, 318, 170)
tw = cv2.getTextSize("Drawing Wall", cv2.FONT_HERSHEY_DUPLEX, 1.9, 4)[0][0]
cv2.putText(b, "Drawing Wall", ((640 - tw) // 2, 90), cv2.FONT_HERSHEY_DUPLEX, 1.9, (255,) * 3, 4, cv2.LINE_AA)
cv2.imwrite(R + "/banner.png", b)
i = scene(432, 432, .72); put(i, "bunny", (190, 140, 240), 216, 380, 320); cv2.imwrite(R + "/icon.png", i)
