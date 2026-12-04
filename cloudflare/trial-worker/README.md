# POS Trial Worker (Cloudflare)

Worker + D1 untuk klaim trial 1x per device (anti reset uninstall/install ulang).

## Setup

```bash
cd cloudflare/trial-worker
wrangler d1 create pos-trial-db
# salin database_id ke wrangler.toml
wrangler d1 execute pos-trial-db --file=./schema.sql
wrangler secret put SERVER_SALT
wrangler deploy
```

## Test

```bash
curl -X POST https://<worker-domain>/trial/claim \
  -H "Content-Type: application/json" \
  -d '{"deviceId":"test-device-001","appId":"com.poskelontong.app"}'
```

Panggilan ulang dengan `deviceId` yang sama harus mengembalikan `activatedAt/expiredAt` yang sama.

## Catatan

- Ganti `TRIAL_API_URL` di `app/build.gradle.kts` dengan URL worker yang sudah di-deploy.
- `SERVER_SALT` adalah secret server, jangan commit.
- Endpoint ini idempotent: tidak memperpanjang/mengulang trial.