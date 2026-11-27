#!/usr/bin/env bash
# Double-clickable macOS Finder launcher for Little Big City — Native PC Port
DIR="$(cd -P "$(dirname "$0")" && pwd)"
exec /bin/bash "$DIR/play.sh" "$@"
