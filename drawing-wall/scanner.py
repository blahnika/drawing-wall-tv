"""Photo of a coloring sheet -> (kind, cut-out drawing, cut-out name)."""
import cv2
import numpy as np
import templates as T


class ScanError(Exception):
    pass


def _find(gray):
    p = cv2.aruco.DetectorParameters()
    p.cornerRefinementMethod = cv2.aruco.CORNER_REFINE_SUBPIX
    corners, ids, _ = cv2.aruco.ArucoDetector(T.DICT, p).detectMarkers(gray)
    groups = {}
    for c, i in zip(corners, [] if ids is None else ids.flatten()):
        if i < len(T.KINDS) * 4:
            groups.setdefault(int(i) // 4, {})[int(i) % 4] = c[0]
    return max(groups.items(), key=lambda g: len(g[1])) if groups else (None, {})


def _even_light(page, blank):
    """Fit a smooth lighting surface to bare paper, then divide it out."""
    h, w = blank.shape
    ys, xs = np.nonzero(blank)
    pick = np.random.default_rng(0).choice(len(ys), min(20000, len(ys)), replace=False)
    ys, xs = ys[pick], xs[pick]
    basis = lambda x, y: np.stack([np.ones_like(x), x, y, x * y, x * x, y * y], -1)
    A, px = basis(xs / w, ys / h), page[ys, xs].astype(np.float64)
    keep = np.ones(len(ys), bool)
    for _ in range(4):                      # drop stray crayon and shadows edges
        co = np.linalg.lstsq(A[keep], px[keep], rcond=None)[0]
        r = (px - A @ co).mean(1)
        keep = np.abs(r) < max(4, 2 * r[keep].std())
    gy, gx = np.mgrid[0:h, 0:w]
    light = basis(gx.ravel() / w, gy.ravel() / h) @ co
    return np.clip(page / np.maximum(light.reshape(h, w, 3), 40) * 255, 0, 255).astype(np.uint8)


def scan(data):
    img = cv2.imdecode(np.frombuffer(data, np.uint8), cv2.IMREAD_COLOR)
    if img is None:
        raise ScanError("I couldn't read that photo. Try taking a new one.")
    s = 2400 / max(img.shape[:2])
    if s < 1:
        img = cv2.resize(img, None, fx=s, fy=s, interpolation=cv2.INTER_AREA)
    idx, found = _find(cv2.cvtColor(img, cv2.COLOR_BGR2GRAY))
    if len(found) < 3:
        raise ScanError(f"I can see {len(found)} of the 4 corner squares. Get the whole page in the photo.")
    kind = T.KINDS[idx]
    src, dst = [], []
    for c, pts in found.items():
        x, y = T.marker_origin(c)
        e = T.MARK - 1
        src.extend(pts)
        dst.extend([(x, y), (x + e, y), (x + e, y + e), (x, y + e)])
    H, _ = cv2.findHomography(np.float32(src), np.float32(dst), cv2.RANSAC, 6)
    if H is None:
        raise ScanError("The page looks too bent. Flatten it and try again.")
    half = np.diag([.5, .5, 1.])
    page = cv2.warpPerspective(img, half @ H, (T.PAGE_W // 2, T.PAGE_H // 2),
                               flags=cv2.INTER_AREA, borderValue=(255, 255, 255))

    x, y, w, h = [v // 2 for v in T.ART]
    mask = cv2.resize(T.silhouette(kind), (w, h), interpolation=cv2.INTER_AREA)
    blank = np.zeros(page.shape[:2], np.uint8)
    blank[y:y + h, x:x + w] = cv2.dilate(mask, np.ones((41, 41))) < 10
    blank[y + h + 10:y + h + 30, x:x + w] = 1
    page = _even_light(page, blank)

    art = page[y:y + h, x:x + w]
    hsv = cv2.cvtColor(art, cv2.COLOR_BGR2HSV).astype(np.float32)
    hsv[..., 1] = np.clip(hsv[..., 1] * 1.35, 0, 255)     # crayon looks pale on a TV
    art = cv2.cvtColor(hsv.astype(np.uint8), cv2.COLOR_HSV2BGR)
    bx, by, bw, bh = cv2.boundingRect(mask)
    art = np.dstack([art, mask])[by:by + bh, bx:bx + bw]

    x, y, w, h = [v // 2 for v in T.NAME]
    box = page[y + 7:y + h - 7, x + 7:x + w - 7]
    ink = np.clip((215 - box.min(2).astype(np.float32)) * 2.5, 0, 255).astype(np.uint8)
    name = None
    if (ink > 120).sum() > 60:
        nx, ny, nw, nh = cv2.boundingRect((ink > 120).astype(np.uint8))
        name = np.dstack([np.full((*ink.shape, 3), 30, np.uint8), ink])[ny:ny + nh, nx:nx + nw]
    return kind, art, name
