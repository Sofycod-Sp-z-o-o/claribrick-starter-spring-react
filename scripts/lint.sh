#!/usr/bin/env bash
# Lint: backend (spotless check, checkstyle) and frontend (eslint, tsc). Works on a fresh clone: it installs what is missing.
set -euo pipefail
cd "$(dirname "$0")/.."
(cd backend && ./gradlew --console=plain spotlessCheck checkstyleMain checkstyleTest)
[ -d frontend/node_modules ] || npm --prefix frontend ci
npm --prefix frontend run lint
