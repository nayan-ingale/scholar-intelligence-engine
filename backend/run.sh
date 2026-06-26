#!/usr/bin/env bash
# Start the Scholar Decision Intelligence backend with its env loaded.
#
# Spring Boot has NO dotenv dependency, so the AI Gateway vars (AI_BASE_URL / AI_API_KEY /
# AI_MODEL) and DB/JWT must be exported BEFORE `spring-boot:run`. This script loads
# backend/.env and does exactly that. Usage:  cd backend && ./run.sh
set -euo pipefail
cd "$(dirname "$0")"
if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  . ./.env
  set +a
else
  echo "⚠  backend/.env not found — AI gateway will be unconfigured (engine-only)." >&2
fi
echo "▶ backend env  AI_BASE_URL=${AI_BASE_URL:-<unset>}  AI_MODEL=${AI_MODEL:-<unset>}  AI_API_KEY=${AI_API_KEY:+set}  DB=${DATABASE_URL:-<unset>}"
exec ./mvnw spring-boot:run
