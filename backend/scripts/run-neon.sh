#!/usr/bin/env bash
# Runs the backend against your Neon database.
# Spring Boot does not read .env files, so this loads ../.env.local (written by `neon init`) into the environment first.
# Uses the direct (unpooled) connection, which suits a long-running app that keeps its own connection pool.
set -euo pipefail
cd "$(dirname "$0")/.."
ENV_FILE="../.env.local"
[ -f "$ENV_FILE" ] || { echo "Missing $ENV_FILE. Run 'neon init' in the repo root first." >&2; exit 1; }
set -a; . "$ENV_FILE"; set +a
: "${DATABASE_URL_UNPOOLED:?DATABASE_URL_UNPOOLED is not set in $ENV_FILE}"
export DATABASE_URL="$DATABASE_URL_UNPOOLED"
exec mvn spring-boot:run
