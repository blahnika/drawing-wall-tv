import json, os, re, threading, time, uuid
import cv2
from flask import Flask, Response, abort, jsonify, request, send_from_directory
import templates as T
from scanner import ScanError, scan

DATA = os.path.abspath(os.environ.get("DATA_DIR", "data"))
KEEP = int(os.environ.get("MAX_DRAWINGS", "200"))
os.makedirs(DATA, exist_ok=True)
INDEX = os.path.join(DATA, "index.json")
lock = threading.Lock()
app = Flask(__name__, static_folder="static")
app.config["MAX_CONTENT_LENGTH"] = 30 * 1024 * 1024
items = json.load(open(INDEX)) if os.path.exists(INDEX) else []


def save():
    with open(INDEX + ".tmp", "w") as f:
        json.dump(items, f)
    os.replace(INDEX + ".tmp", INDEX)


def drop(i):
    for n in (f"{i}.png", f"{i}-name.png"):
        p = os.path.join(DATA, n)
        if os.path.exists(p):
            os.remove(p)


@app.get("/")
def home(): return send_from_directory("static", "scan.html")

@app.get("/tv")
def tv(): return send_from_directory("static", "tv.html")

@app.get("/api/drawings")
def drawings():
    r = jsonify(items); r.headers["Cache-Control"] = "no-store"; return r

@app.get("/img/<path:name>")
def img(name): return send_from_directory(DATA, name, max_age=86400) if name.endswith(".png") else abort(404)

@app.get("/sheet/<kind>.png")
def sheet(kind):
    if kind not in T.KINDS: abort(404)
    return Response(cv2.imencode(".png", T.page(kind))[1].tobytes(), mimetype="image/png")

@app.get("/print")
def printable():
    return "<title>Sheets</title><style>@page{size:letter;margin:0}body{margin:0}img{width:100%;display:block;break-after:page}</style>" + \
        "".join(f'<img src="/sheet/{k}.png" alt="{k}">' for k in T.KINDS)

@app.post("/api/scan")
def upload():
    f = request.files.get("photo")
    if not f: return jsonify(error="No photo arrived."), 400
    try:
        kind, art, name = scan(f.read())
    except ScanError as e:
        return jsonify(error=str(e)), 422
    i = uuid.uuid4().hex[:12]
    cv2.imwrite(os.path.join(DATA, f"{i}.png"), art)
    if name is not None: cv2.imwrite(os.path.join(DATA, f"{i}-name.png"), name)
    item = dict(id=i, kind=kind, name=name is not None, t=time.time())
    with lock:
        items.append(item)
        while len(items) > KEEP: drop(items.pop(0)["id"])
        save()
    return jsonify(item)

@app.post("/api/delete/<i>")
def delete(i):
    if not re.fullmatch(r"[0-9a-f]{12}", i): abort(404)
    with lock:
        items[:] = [x for x in items if x["id"] != i]
        drop(i); save()
    return jsonify(ok=True)


if __name__ == "__main__":
    from waitress import serve
    port = int(os.environ.get("PORT", "8080"))
    print(f"Drawing wall on port {port}: / to scan, /tv for the TV, /print for sheets")
    serve(app, host="0.0.0.0", port=port)
