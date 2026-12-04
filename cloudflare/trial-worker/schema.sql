CREATE TABLE IF NOT EXISTS trials (
  device_hash TEXT PRIMARY KEY,
  activated_at INTEGER NOT NULL,
  expired_at INTEGER NOT NULL,
  created_at INTEGER NOT NULL
);
