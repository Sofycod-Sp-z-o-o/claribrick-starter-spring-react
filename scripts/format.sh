#!/usr/bin/env bash
# Format: backend (spotless, google-java-format) and frontend (prettier). `scripts/format.sh --check` only checks and changes nothing.
set -euo pipefail
cd "$(dirname "$0")/.."
check=false
[ "${1:-}" = "--check" ] && check=true
[ -d frontend/node_modules ] || npm --prefix frontend ci
if $check; then
  (cd backend && ./gradlew --console=plain spotlessCheck)
  npm --prefix frontend run format:check
else
  (cd backend && ./gradlew --console=plain spotlessApply)
  npm --prefix frontend run format
fi
