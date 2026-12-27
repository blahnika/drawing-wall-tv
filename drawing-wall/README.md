# Drawing Wall

Kids color a sheet, a phone photographs it, and it comes alive on the TV.

## Run it on a Mac

    bash start-mac.sh

It prints the addresses to open and keeps the Mac awake. If macOS asks, allow incoming
connections and local network access. Mac addresses use port 8080.

## Run it with Docker (Unraid)

    docker compose up -d --build

Without Docker: `pip install -r requirements.txt && python server.py` (port 8080).

| Page | Open on |
|---|---|
| `http://SERVER-IP:8090/` | Phone: scan and remove drawings |
| `http://SERVER-IP:8090/tv` | TV browser |
| `http://SERVER-IP:8090/print` | Computer: print sheets |

## Good to know

- Print at any scale, as long as all four corner squares are on the page.
- Drawings are saved in `./data`. The TV shows the newest 18.
- There is no login. Keep it on your home network.
- To add an animal: add its name to the END of `KINDS` in `templates.py`, draw it in
  `silhouette()` and `details()`, then add its size to `SIZE` in `static/tv.html`.
  Unlisted kinds move like fish unless you add a branch in `step()`. The marker set fits 12 animals.
