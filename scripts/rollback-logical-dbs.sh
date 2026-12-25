#!/usr/bin/env bash
# Roll back logical DDL and drop wallet_00..wallet_63 plus user/config schemas.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib-mysql.sh
source "$ROOT/scripts/lib-mysql.sh"

require_mysql_env

wait_mysql "$MYSQL_USER_HOST" "$MYSQL_USER_PORT"
wait_mysql "$MYSQL_WALLET0_HOST" "$MYSQL_WALLET0_PORT"
wait_mysql "$MYSQL_WALLET1_HOST" "$MYSQL_WALLET1_PORT"

for shard in $(seq 0 63); do
  db="$(printf 'wallet_%02d' "$shard")"
  read -r host port <<<"$(wallet_target "$shard")"
  if mysql_exec "$host" "$port" -N -e "SHOW DATABASES LIKE '${db}'" | grep -qx "$db"; then
    mysql_exec "$host" "$port" "$db" < "$ROOT/sql/mysql/R4__wallet_preference.sql"
    mysql_exec "$host" "$port" "$db" < "$ROOT/sql/mysql/R3__wallet_logical.sql"
    mysql_exec "$host" "$port" -e "DROP DATABASE IF EXISTS \`${db}\`;"
  fi
done

if mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" -N -e "SHOW DATABASES LIKE 'config_db'" | grep -qx "config_db"; then
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/R13__wallet_admin.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/R12__admin_user_permissions.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/R7__auth_config.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/R6__admin.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" config_db < "$ROOT/sql/mysql/R2__config.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" -e "DROP DATABASE IF EXISTS config_db;"
fi

if mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" -N -e "SHOW DATABASES LIKE 'user_db'" | grep -qx "user_db"; then
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/R11__user_restriction.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/R10__user_bank_card.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/R9__user_login.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/R8__user_register_identity.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" user_db < "$ROOT/sql/mysql/R1__user.sql"
  mysql_exec "$MYSQL_USER_HOST" "$MYSQL_USER_PORT" -e "DROP DATABASE IF EXISTS user_db;"
fi

echo "rolled back user_db, config_db, and wallet_00..wallet_63"
