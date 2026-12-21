# Game API

Java 21 + Maven scaffold for the game API service.

Current unlock scope: `SCAFFOLD_ONLY`. This tree contains module skeletons, shard routing infrastructure, MySQL DDL/rollback, local environment files, and test/static-check bases. Business APIs and business rules are not implemented.

## Local environment

1. Copy `.env.example` to `.env` and replace placeholder secrets.
2. Start dependencies: `docker compose -f docker-compose.dev.yml --env-file .env up -d`
3. Initialize schemas: `set -a && source .env && set +a && ./scripts/init-logical-dbs.sh`
4. Roll back: `./scripts/rollback-logical-dbs.sh`

Passwords and JDBC URLs are read from environment variables only. Do not commit `.env`.

First period layout: `wallet_00`–`wallet_31` on `mysql-wallet-0`, `wallet_32`–`wallet_63` on `mysql-wallet-1`.

See `task-state.json` and `sql/`.
