export default {
  async fetch(request, env) {
    if (request.method !== "POST") {
      return json({ ok: false, error: "METHOD_NOT_ALLOWED" }, 405);
    }

    const url = new URL(request.url);
    if (url.pathname !== "/trial/claim") {
      return json({ ok: false, error: "NOT_FOUND" }, 404);
    }

    let body;
    try {
      body = await request.json();
    } catch {
      return json({ ok: false, error: "INVALID_JSON" }, 400);
    }

    const deviceId = typeof body?.deviceId === "string" ? body.deviceId.trim() : "";
    const appId = typeof body?.appId === "string" ? body.appId.trim() : "";

    if (!deviceId || deviceId.length < 8 || deviceId.length > 128) {
      return json({ ok: false, error: "INVALID_DEVICE_ID" }, 400);
    }
    if (appId !== "com.poskelontong.app") {
      return json({ ok: false, error: "INVALID_APP" }, 400);
    }

    const salt = env.SERVER_SALT || "";
    if (!salt) {
      return json({ ok: false, error: "SERVER_MISCONFIGURED" }, 500);
    }

    const deviceHash = await sha256Hex(`${appId}:${deviceId}:${salt}`);
    const now = Date.now();
    const trialMs = 7 * 24 * 60 * 60 * 1000;
    const expiredAt = now + trialMs;

    // Idempotent: hanya insert jika belum ada.
    await env.DB.prepare(
      `INSERT INTO trials (device_hash, activated_at, expired_at, created_at)
       VALUES (?, ?, ?, ?)
       ON CONFLICT(device_hash) DO NOTHING`
    ).bind(deviceHash, now, expiredAt, now).run();

    const row = await env.DB.prepare(
      `SELECT activated_at, expired_at FROM trials WHERE device_hash = ?`
    ).bind(deviceHash).first();

    if (!row) {
      return json({ ok: false, error: "NOT_FOUND_AFTER_INSERT" }, 500);
    }

    return json({
      ok: true,
      type: "TRIAL",
      activatedAt: Number(row.activated_at),
      expiredAt: Number(row.expired_at),
    }, 200);
  }
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
    },
  });
}

async function sha256Hex(text) {
  const bytes = new TextEncoder().encode(text);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return [...new Uint8Array(digest)].map((b) => b.toString(16).padStart(2, "0")).join("");
}
