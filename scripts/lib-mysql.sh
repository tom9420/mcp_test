#!/usr/bin/env bash
# Shared MySQL helpers. Credentials must come from the environment.
set -euo pipefail

require_env() {
  local name="$1"
  if [[ -z "${!name:-}" ]]; then
    echo "missing required environment variable: ${name}" >&2
    exit 1
  fi
}

require_mysql_env() {
  require_env MYSQL_ROOT_PASSWORD
  require_env MYSQL_USER_HOST
  require_env MYSQL_USER_PORT
  require_env MYSQL_WALLET0_HOST
  require_env MYSQL_WALLET0_PORT
  require_env MYSQL_WALLET1_HOST
  require_env MYSQL_WALLET1_PORT
}

mysql_exec() {
  local host="$1"
  local port="$2"
  shift 2
  MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -h "$host" -P "$port" -u root --protocol=TCP "$@"
}

wait_mysql() {
  local host="$1"
  local port="$2"
  local i
  for i in $(seq 1 60); do
    if mysql_exec "$host" "$port" -e "SELECT 1" >/dev/null 2>&1; then
      return 0
    fi
    sleep 2
  done
  echo "MySQL ${host}:${port} is not ready" >&2
  exit 1
}

wallet_target() {
  local shard="$1"
  if (( shard < 32 )); then
    echo "${MYSQL_WALLET0_HOST} ${MYSQL_WALLET0_PORT}"
  else
    echo "${MYSQL_WALLET1_HOST} ${MYSQL_WALLET1_PORT}"
  fi
}
