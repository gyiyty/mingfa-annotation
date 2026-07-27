#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:8088/api/v1}"
COOKIE_JAR="$(mktemp)"
RESPONSE_BODY="$(mktemp)"
trap 'rm -f "$COOKIE_JAR" "$RESPONSE_BODY"' EXIT

request_status() {
  curl --noproxy '*' -sS -o "$RESPONSE_BODY" -w '%{http_code}' "$@"
}

expect_status() {
  local expected="$1"
  local actual="$2"
  local label="$3"
  if [[ "$actual" != "$expected" ]]; then
    printf 'FAIL %-34s expected=%s actual=%s\n' "$label" "$expected" "$actual" >&2
    cat "$RESPONSE_BODY" >&2
    exit 1
  fi
  printf 'PASS %-34s HTTP %s\n' "$label" "$actual"
}

status="$(request_status "$BASE_URL/tasks")"
expect_status 401 "$status" "anonymous request rejected"

status="$(request_status -X POST -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin@12345"}' "$BASE_URL/auth/login")"
expect_status 403 "$status" "login without CSRF rejected"

status="$(request_status -c "$COOKIE_JAR" "$BASE_URL/auth/csrf")"
expect_status 200 "$status" "CSRF token issued"
csrf="$(jq -r '.token' "$RESPONSE_BODY")"

status="$(request_status -b "$COOKIE_JAR" -c "$COOKIE_JAR" -X POST \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $csrf" \
  -d '{"username":"admin","password":"Admin@12345"}' "$BASE_URL/auth/login")"
expect_status 200 "$status" "administrator login"
admin_id="$(jq -r '.id' "$RESPONSE_BODY")"
jq -e '.role == "ADMIN" and .mustChangePassword == true' "$RESPONSE_BODY" >/dev/null

status="$(request_status -b "$COOKIE_JAR" "$BASE_URL/dashboard")"
expect_status 428 "$status" "initial password gate"

status="$(request_status -b "$COOKIE_JAR" -c "$COOKIE_JAR" -X POST \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $csrf" \
  -d '{"oldPassword":"Admin@12345","newPassword":"Smoke@12345"}' "$BASE_URL/auth/change-password")"
expect_status 200 "$status" "mandatory password change"

status="$(request_status -b "$COOKIE_JAR" "$BASE_URL/dashboard")"
expect_status 200 "$status" "authenticated dashboard"
jq -e 'has("laws") and has("articles") and has("assigned")' "$RESPONSE_BODY" >/dev/null

status="$(request_status -b "$COOKIE_JAR" -G --data-urlencode 'q=数据安全' "$BASE_URL/search")"
expect_status 200 "$status" "Chinese full-text search"
jq -e 'type == "array"' "$RESPONSE_BODY" >/dev/null

status="$(request_status -b "$COOKIE_JAR" -X POST \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $csrf" \
  -d '{"password":"Admin@12345"}' "$BASE_URL/users/$admin_id/reset-password")"
expect_status 200 "$status" "restore initial demo password"

printf '\nAPI smoke suite completed successfully.\n'
