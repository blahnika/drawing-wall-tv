"""Coloring-sheet artwork. Each shape lives in a 1400x1320 box, facing right."""
import cv2
import numpy as np

PAGE_W, PAGE_H = 1700, 2200            # US Letter at 200 dpi
ART = (150, 330, 1400, 1320)           # x, y, w, h of the drawing area
NAME = (350, 1790, 1000, 220)          # x, y, w, h of the name box
MARK, MARGIN = 170, 90
DICT = cv2.aruco.getPredefinedDictionary(cv2.aruco.DICT_4X4_50)
KINDS = ["bunny", "penguin", "dino", "bird", "fish"]   # order sets marker ids
AA = cv2.LINE_AA


def marker_origin(corner):             # 0=TL 1=TR 2=BR 3=BL
    r, b = PAGE_W - MARGIN - MARK, PAGE_H - MARGIN - MARK
    return [(MARGIN, MARGIN), (r, MARGIN), (r, b), (MARGIN, b)][corner]


def silhouette(kind):
    m = np.zeros((ART[3], ART[2]), np.uint8)
    el = lambda x, y, a, b, rot=0: cv2.ellipse(m, (x, y), (a, b), rot, 0, 360, 255, -1)
    po = lambda *p: cv2.fillPoly(m, [np.array(p, np.int32)], 255)
    ln = lambda a, b, w: cv2.line(m, a, b, 255, w)
    if kind == "bunny":
        el(560, 830, 370, 290); el(980, 560, 240, 210)
        el(850, 270, 78, 235, -14); el(1030, 265, 78, 235, 8)
        el(190, 800, 110, 110); el(470, 1120, 240, 85)
        el(830, 970, 100, 190); el(870, 1130, 140, 75)
    elif kind == "penguin":
        el(700, 740, 340, 470); el(700, 370, 260, 260)
        el(350, 760, 85, 270, 22); el(1050, 760, 85, 270, -22)
        el(550, 1210, 160, 70); el(850, 1210, 160, 70)
    elif kind == "dino":
        for x, y in [(330, 570), (500, 490), (680, 490), (840, 540)]:
            po((x - 95, y + 80), (x, y - 130), (x + 95, y + 80))
        el(600, 780, 380, 270); ln((860, 720), (1060, 360), 190)
        el(1130, 300, 195, 130); po((330, 600), (40, 1010), (110, 1060), (420, 980))
        ln((420, 950), (420, 1190), 170); ln((790, 950), (790, 1190), 170)
    elif kind == "bird":
        el(700, 680, 410, 280); el(1050, 470, 210, 210)
        po((1220, 400), (1370, 490), (1210, 560))
        po((400, 560), (80, 420), (130, 610), (60, 790), (400, 800))
    elif kind == "fish":
        el(790, 660, 460, 320); po((430, 660), (90, 330), (170, 660), (90, 990))
        po((560, 440), (720, 160), (1000, 420)); po((640, 900), (700, 1160), (930, 900))
    m = cv2.GaussianBlur(m, (0, 0), 14)               # rounds off the joins
    return np.where(m > 127, 255, 0).astype(np.uint8)


def details(img, kind):
    k, g = (40, 40, 40), (150, 150, 150)
    eye = lambda x, y, r=32: (cv2.circle(img, (x, y), r, k, -1, AA),
                              cv2.circle(img, (x + 10, y - 11), r // 3, (255,) * 3, -1, AA))
    arc = lambda x, y, a, b, s, e, rot=0: cv2.ellipse(img, (x, y), (a, b), rot, s, e, g, 5, AA)
    if kind == "bunny":
        eye(1060, 520); cv2.ellipse(img, (1190, 590), (24, 18), 0, 0, 360, k, -1, AA)
        arc(850, 275, 36, 160, 0, 360, -14); arc(1030, 270, 36, 160, 0, 360, 8)
        arc(470, 930, 210, 190, 170, 350); arc(1130, 620, 60, 45, 20, 140)
    elif kind == "penguin":
        arc(700, 800, 230, 350, 0, 360); eye(610, 350); eye(790, 350)
        cv2.polylines(img, [np.array([(640, 430), (760, 430), (700, 510)])], True, g, 5, AA)
    elif kind == "dino":
        eye(1160, 265); arc(1190, 330, 100, 45, 20, 150)
        for x, y, r in [(450, 760, 50), (610, 690, 38), (720, 830, 55), (540, 900, 32)]:
            arc(x, y, r, r, 0, 360)
    elif kind == "bird":
        eye(1090, 430); arc(610, 670, 240, 140, 0, 360, 10)
        arc(560, 670, 130, 70, 20, 170, 10); cv2.line(img, (1235, 480), (1340, 490), g, 5, AA)
    elif kind == "fish":
        eye(1080, 590, 38); arc(930, 660, 90, 200, 270, 450); arc(1170, 720, 60, 40, 30, 150)
        for x, y in [(560, 580), (690, 580), (560, 740), (690, 740), (820, 660)]:
            arc(x, y, 50, 50, 270, 450)


def page(kind):
    img = np.full((PAGE_H, PAGE_W, 3), 255, np.uint8)
    idx = KINDS.index(kind)
    for c in range(4):
        x, y = marker_origin(c)
        tag = cv2.aruco.generateImageMarker(DICT, idx * 4 + c, MARK)
        img[y:y + MARK, x:x + MARK] = tag[..., None]
    x, y, w, h = ART
    art = img[y:y + h, x:x + w]
    details(art, kind)
    cs, _ = cv2.findContours(silhouette(kind), cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    cv2.drawContours(art, cs, -1, (30, 30, 30), 7, AA)
    x, y, w, h = NAME
    cv2.rectangle(img, (x, y), (x + w, y + h), (170, 170, 170), 3)
    for text, cy, s in [("Color me!", 200, 2.6), ("My name", 1760, 1.4)]:
        tw = cv2.getTextSize(text, cv2.FONT_HERSHEY_DUPLEX, s, 3)[0][0]
        cv2.putText(img, text, ((PAGE_W - tw) // 2, cy), cv2.FONT_HERSHEY_DUPLEX, s, (60, 60, 60), 3, AA)
    return img


if __name__ == "__main__":
    from PIL import Image
    pages = [Image.fromarray(page(k)) for k in KINDS]
    pages[0].save("coloring-sheets.pdf", save_all=True, append_images=pages[1:], resolution=200)
