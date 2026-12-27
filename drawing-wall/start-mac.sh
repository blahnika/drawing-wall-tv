#!/bin/bash
# Usage: bash start-mac.sh   (stop with Ctrl-C)
set -e
cd "$(dirname "$0")"
command -v python3 >/dev/null || { echo "Install Python first: brew install python"; exit 1; }
[ -d .venv ] || python3 -m venv .venv
.venv/bin/python -m pip install -q -r requirements.txt
export PORT="${PORT:-8080}"
IP=$(ipconfig getifaddr en0 2>/dev/null || ipconfig getifaddr en1 2>/dev/null || echo YOUR-MAC-IP)
echo "iPhone/iPad:  http://$IP:$PORT"
echo "TV or Mac:    http://$IP:$PORT/tv"
echo "Print sheets: http://localhost:$PORT/print"
(sleep 2; open "http://localhost:$PORT/tv") 2>/dev/null &
if command -v caffeinate >/dev/null; then exec caffeinate -di .venv/bin/python server.py; fi
exec .venv/bin/python server.py
