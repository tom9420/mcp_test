#!/usr/bin/env bash
# Create user/config schemas and wallet_00..wallet_63, then apply DDL.
# First period: wallet_00-31 on primary0, wallet_32-63 on primary1.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib-mysql.sh
source "$ROOT/scripts/lib-mysql.sh"

require_mysql_env
require_env MYSQL_USER
require_env MYSQL_PASSWORD
require_env CANAL_USER
require_env CANAL_PASSWORD

wait_mysql "$MYSQL_USER_HOST" "$MYSQL_USER_PORT"
wait_mysql "$MYSQL_WALLET0_HOST" "$MYSQL_WALLET0_PORT"
wait_mysql "$MYSQL_WALLET1_HOST" "$MYSQL_WALLET1_PORT"

mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" -e \
  "CREATE DATABASE IF NOT EXISTS user_db DEFAULT CHARACTER SET utf8mb4;
   CREATE DATABASE IF NOT EXISTS config_db DEFAULT CHARACTER SET utf8mb4;"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/V1__user.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/V8__user_register_identity.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/V9__user_login.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/V10__user_bank_card.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/V11__user_restriction.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/V2__config.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/V2_1__shard_route_seed.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/V6__admin.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/V7__auth_config.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/V12__admin_user_permissions.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/V13__wallet_admin.sql"
mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" -e \
  "CREATE USER IF NOT EXISTS '${MYSQL_USER}'@'%' IDENTIFIED BY '${MYSQL_PASSWORD}';
   GRANT ALL ON user_db.* TO '${MYSQL_USER}'@'%';
   GRANT ALL ON config_db.* TO '${MYSQL_USER}'@'%';
   FLUSH PRIVILEGES;"

grant_canal() {
  local host="$1"
  local port="$2"
  mysql_exec "$host" "$port" -e \
    "CREATE USER IF NOT EXISTS '${CANAL_USER}'@'%' IDENTIFIED BY '${CANAL_PASSWORD}';
     GRANT SELECT, REPLICATION SLAVE, REPLICATION CLIENT ON *.* TO '${CANAL_USER}'@'%';
     FLUSH PRIVILEGES;"
}

grant_canal "$MYSQL_WALLET0_HOST" "$MYSQL_WALLET0_PORT"
grant_canal "$MYSQL_WALLET1_HOST" "$MYSQL_WALLET1_PORT"

for shard in $(seq 0 63); do
  db="$(printf 'wallet_%02d' "$shard")"
  read -r host port <<<"$(wallet_target "$shard")"
  mysql_exec "$host" "$port" -e \
    "CREATE DATABASE IF NOT EXISTS \`${db}\` DEFAULT CHARACTER SET utf8mb4;
     CREATE USER IF NOT EXISTS '${MYSQL_USER}'@'%' IDENTIFIED BY '${MYSQL_PASSWORD}';
     GRANT ALL ON \`${db}\`.* TO '${MYSQL_USER}'@'%';"
  mysql_exec "$host" "$port" "$db" < "$ROOT/sql/mysql/V3__wallet_logical.sql"
  mysql_exec "$host" "$port" "$db" < "$ROOT/sql/mysql/V4__wallet_preference.sql"
done

echo "initialized user_db, config_db, and wallet_00..wallet_63"
