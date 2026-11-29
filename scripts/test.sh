#!/usr/bin/env bash
# Tests: backend (JUnit on a real PostgreSQL) and frontend (vitest).
# The backend tests start their own throw-away PostgreSQL with Testcontainers (Docker must be running), or use the database named by
# TEST_DATABASE_URL (see .env.example; CI does). They never touch the development data.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -z "${TEST_DATABASE_URL:-}" ] && ! docker info >/dev/null 2>&1; then
  echo "Docker is not running and TEST_DATABASE_URL is not set: the backend tests need a PostgreSQL (see .env.example)." >&2
  exit 1
fi

(cd backend && ./gradlew --console=plain test)
[ -d frontend/node_modules ] || npm --prefix frontend ci
npm --prefix frontend test
