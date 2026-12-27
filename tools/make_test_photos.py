"""Makes fake phone photos and the Python scanner's answers, for core/src/test. Rerun if scanner.py changes."""
import os, sys
import cv2, numpy as np
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "drawing-wall"))
import templates as T
from scanner import scan
OUT = os.path.join(ROOT, "core/src/test/resources")
COL = dict(bunny=(170, 120, 235), penguin=(190, 120, 60), dino=(80, 180, 90), bird=(60, 150, 240), fish=(60, 90, 235))
rng = np.random.default_rng(1)
W, H = 1500, 2000
for n, k in enumerate(T.KINDS):
    p = T.page(k); x, y, w, h = T.ART
    lay = np.full_like(p, 255)
    for _ in range(420):
        a = rng.integers([x + 40, y + 20], [x + w - 40, y + h - 20]); d = int(rng.integers(-150, 150))
        cv2.line(lay, (int(a[0]), int(a[1])), (int(a[0]) + 260, int(a[1]) + d), COL[k], 9)
    m = cv2.dilate(T.silhouette(k), np.ones((15, 15))) > 0
    r = p[y:y+h, x:x+w]; r[m] = np.minimum(r, lay[y:y+h, x:x+w])[m]
    cv2.putText(p, ["Mia", "Sam", "Leo", "Ana", "Max"][n], (560, 1960), cv2.FONT_HERSHEY_SCRIPT_SIMPLEX, 6, (40, 40, 40), 16)
    M = cv2.getPerspectiveTransform(np.float32([[0, 0], [1700, 0], [1700, 2200], [0, 2200]]),
                                    np.float32([[170, 200], [1260, 250], [1400, 1800], [60, 1750]]))
    im = cv2.warpPerspective(p, M, (W, H), flags=cv2.INTER_AREA, borderValue=(110, 60, 30)).astype(float)
    gy, gx = np.mgrid[0:H, 0:W]
    im *= (.55 + .4 * gx / W - .15 * gy / H)[..., None] * np.array([.72, .88, 1])
    im = np.clip(im + rng.normal(0, 3, im.shape), 0, 255).astype(np.uint8)
    if n == 0: cv2.imwrite(f"{OUT}/two-corners.jpg", im[:1200], [cv2.IMWRITE_JPEG_QUALITY, 80])
    if n % 2: im = cv2.rotate(im, cv2.ROTATE_90_CLOCKWISE)
    cv2.imwrite(f"{OUT}/{k}.jpg", im, [cv2.IMWRITE_JPEG_QUALITY, 82])
    kind, art, name = scan(open(f"{OUT}/{k}.jpg", "rb").read())
    assert kind == k and name is not None
    cv2.imwrite(f"{OUT}/{k}-art.png", art)
