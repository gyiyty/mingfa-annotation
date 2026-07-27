#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:8088/api/v1}"
CURRENT_ADMIN_PASSWORD="${CURRENT_ADMIN_PASSWORD:?Set CURRENT_ADMIN_PASSWORD to the current demo admin password}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

csrf_body="$(curl --noproxy '*' -fsS -c "$COOKIE_JAR" "$BASE_URL/auth/csrf")"
csrf="$(jq -r '.token' <<<"$csrf_body")"
principal="$(curl --noproxy '*' -fsS -b "$COOKIE_JAR" -c "$COOKIE_JAR" -X POST \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $csrf" \
  -d "{\"username\":\"admin\",\"password\":\"$CURRENT_ADMIN_PASSWORD\"}" "$BASE_URL/auth/login")"
admin_id="$(jq -r '.id' <<<"$principal")"

curl --noproxy '*' -fsS -b "$COOKIE_JAR" -X POST \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $csrf" \
  -d '{"password":"Admin@12345"}' "$BASE_URL/users/$admin_id/reset-password" >/dev/null
printf 'Demo administrator restored to its initial password.\n'
