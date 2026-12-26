# backend — Thin Routing & Config Proxy Starter (Fase 1A–1B)

Cukup **1 layanan ringan** (Cloudflare Workers atau Go/Hono + Postgres + R2/CDN) dengan **4 endpoint** sesuai [`docs/ARCHITECTURE.md`](../docs/ARCHITECTURE.md):
1. `POST /v1/attest/session` — Verifikasi Apple `App Attest` / Play Integrity → short-lived JWT (`15m`).
2. `POST /v1/route` & `POST /v1/geocode` — Proxy ke Stadia Maps Valhalla (server-side API key), cek `device_quotas`, rate limit, & daily spend circuit breaker.
3. `GET /v1/config/parser` — Serve immutable JSON ruleset OTA + header `X-Peta-Signature` (Ed25519).
4. `POST /v1/telemetry` — Batch ≤ 10 KB strict allowlist (tolak HTTP 400 jika ada field PII seperti `street`, `address`, `lat`, `lng`, `url`, `title`).
