#!/usr/bin/env bash
# Apply wallet logical DDL. Prefer scripts/init-logical-dbs.sh for the 64-db first-period layout.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib-mysql.sh
source "$ROOT/scripts/lib-mysql.sh"

require_mysql_env
START="${START:-0}"
END="${END:-63}"

for shard in $(seq "$START" "$END"); do
  db="$(printf 'wallet_%02d' "$shard")"
  read -r host port <<<"$(wallet_target "$shard")"
  wait_mysql "$host" "$port"
  mysql_exec "$host" "$port" -e \
    "CREATE DATABASE IF NOT EXISTS \`${db}\` DEFAULT CHARACTER SET utf8mb4;"
  mysql_exec "$host" "$port" "$db" < "$ROOT/sql/mysql/V3__wallet_logical.sql"
  mysql_exec "$host" "$port" "$db" < "$ROOT/sql/mysql/V4__wallet_preference.sql"
done
