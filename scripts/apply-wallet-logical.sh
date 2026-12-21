#!/usr/bin/env bash
# Create wallet_00..wallet_63 and apply logical DDL.
# DDL session may select a schema; application pools must still use wallet_xx.table prefixes.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MYSQL_HOST="${MYSQL_HOST:-127.0.0.1}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
MYSQL_USER="${MYSQL_USER:-game}"
MYSQL_PWD="${MYSQL_PWD:-change-me}"
START="${START:-0}"
END="${END:-63}"

for i in $(seq -w "$START" "$END"); do
  db="wallet_${i}"
  mysql -h "$MYSQL_HOST" -P "$MYSQL_PORT" -u "$MYSQL_USER" -p"$MYSQL_PWD" \
    -e "CREATE DATABASE IF NOT EXISTS \`${db}\` DEFAULT CHARACTER SET utf8mb4;"
  mysql -h "$MYSQL_HOST" -P "$MYSQL_PORT" -u "$MYSQL_USER" -p"$MYSQL_PWD" "$db" \
    < "$ROOT/sql/mysql/V3__wallet_logical.sql"
done
