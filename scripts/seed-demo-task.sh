#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:8088/api/v1}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

csrf_body="$(curl --noproxy '*' -fsS -c "$COOKIE_JAR" "$BASE_URL/auth/csrf")"
csrf="$(jq -r '.token' <<<"$csrf_body")"
curl --noproxy '*' -fsS -b "$COOKIE_JAR" -c "$COOKIE_JAR" -X POST \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $csrf" \
  -d '{"username":"admin","password":"Admin@12345"}' "$BASE_URL/auth/login" >/dev/null

tasks="$(curl --noproxy '*' -fsS -b "$COOKIE_JAR" "$BASE_URL/tasks?size=100")"
existing_id="$(jq -r '.items[] | select(.name == "示例数据安全办法标注任务") | .id' <<<"$tasks" | head -n 1)"
if [[ -n "$existing_id" ]]; then
  printf 'Demo task already exists: %s\n' "$existing_id"
  exit 0
fi

law_id="$(curl --noproxy '*' -fsS -b "$COOKIE_JAR" "$BASE_URL/laws?size=20" | jq -r '.items[0].id')"
assignee_id="$(curl --noproxy '*' -fsS -b "$COOKIE_JAR" "$BASE_URL/users/annotators" | jq -r '.[0].id')"
schema_id="$(curl --noproxy '*' -fsS -b "$COOKIE_JAR" "$BASE_URL/schemas" | jq -r '.[0].id')"
payload="$(jq -n --arg lawId "$law_id" --arg assigneeId "$assignee_id" --arg schemaId "$schema_id" \
  '{name:"示例数据安全办法标注任务",lawId:$lawId,assigneeId:$assigneeId,schemaId:$schemaId}')"

created="$(curl --noproxy '*' -fsS -b "$COOKIE_JAR" -X POST \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $csrf" -d "$payload" "$BASE_URL/tasks")"
printf 'Created demo task: %s\n' "$(jq -r '.id' <<<"$created")"
