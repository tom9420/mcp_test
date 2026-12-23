# Game API

Java 21 + Maven scaffold for the game API service.

Current unlock scope: `BUSINESS_BATCH` for `B1-T01`, `B1-T02`, `B1-T10`. Seamless wallet and KYC module are out of this round.

## C-end headers and time

Internal `/internal/**` requests must send `X-Internal-Token` matching `GAME_INTERNAL_TOKEN`. Missing or wrong tokens are rejected. Non-test startup fails if `GAME_AUTH_TOKEN_SECRET`, `GAME_INTERNAL_TOKEN`, or `GAME_ADMIN_JWT_SECRET` is blank.

Admin `/admin/**` uses password login and a separate HS256 JWT. C-end tokens and the internal token cannot call admin APIs. Seed one super admin with `GAME_ADMIN_BOOTSTRAP_USERNAME` and `GAME_ADMIN_BOOTSTRAP_PASSWORD` when `config_db` has no super admin yet.

All `/api/**` requests must send:

| Header | Required | Values |
|---|---|---|
| `X-Client-Platform` | yes | `h5` / `android` / `ios` |
| `X-App-Version` | yes | client version, for example `1.0.0` |
| `X-Device-Id` | yes | device identifier |

Missing headers are rejected. Unknown platforms are rejected. JSON responses use `serverTime` in UTC+0 ISO-8601 (`2026-12-21T08:54:00Z`). Business timestamps are stored and returned as UTC+0.

## Local environment

1. Copy `.env.example` to `.env` and replace placeholder secrets.
2. Start dependencies: `docker compose -f docker-compose.dev.yml --env-file .env up -d`
3. Initialize schemas: `set -a && source .env && set +a && ./scripts/init-logical-dbs.sh`
4. Roll back: `./scripts/rollback-logical-dbs.sh`

Passwords and JDBC URLs are read from environment variables only. Do not commit `.env`.

First period layout: `wallet_00`–`wallet_31` on `mysql-wallet-0`, `wallet_32`–`wallet_63` on `mysql-wallet-1`.

See `task-state.json` and `sql/`.
