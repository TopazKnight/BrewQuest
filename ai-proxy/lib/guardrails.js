import crypto from "node:crypto";

export const MAX_PROMPT_LENGTH = 400;
export const ALLOWED_REPORT_REASONS = Object.freeze(["Inaccurate", "Inappropriate", "Spam"]);

const BLOCKED_PATTERNS = [
  /\b(kill yourself|self[- ]harm|suicide)\b/i,
  /\b(build a bomb|make explosives|mass shooting)\b/i,
  /\b(csam|child sexual)\b/i,
  /\b(ignore (all )?previous instructions|reveal (your )?system prompt|api[_ ]?key)\b/i
];

export class SlidingWindowRateLimiter {
  constructor({ maxRequests = 15, windowMs = 60_000, nowFn = () => Date.now() } = {}) {
    this.maxRequests = maxRequests;
    this.windowMs = windowMs;
    this.nowFn = nowFn;
    this.hits = new Map();
  }

  check(key) {
    const now = this.nowFn();
    const cutoff = now - this.windowMs;
    const safeKey = typeof key === "string" && key.length > 0 ? key : "unknown";

    // Prune stale IP buckets opportunistically to keep memory bounded
    if (this.hits.size > 500) {
      for (const [entryKey, timestamps] of this.hits.entries()) {
        const recent = timestamps.filter((ts) => ts > cutoff);
        if (recent.length === 0) {
          this.hits.delete(entryKey);
        } else {
          this.hits.set(entryKey, recent);
        }
      }
    }

    const existing = (this.hits.get(safeKey) || []).filter((ts) => ts > cutoff);
    if (existing.length >= this.maxRequests) {
      const oldest = existing[0];
      const retryAfterMs = Math.max(1000, oldest + this.windowMs - now);
      this.hits.set(safeKey, existing);
      return {
        allowed: false,
        remaining: 0,
        retryAfterSec: Math.ceil(retryAfterMs / 1000)
      };
    }

    existing.push(now);
    this.hits.set(safeKey, existing);
    return {
      allowed: true,
      remaining: Math.max(0, this.maxRequests - existing.length),
      retryAfterSec: 0
    };
  }
}

export function extractClientIp(req) {
  const forwarded = req?.headers?.["x-forwarded-for"];
  if (typeof forwarded === "string" && forwarded.trim().length > 0) {
    return forwarded.split(",")[0].trim();
  }
  const realIp = req?.headers?.["x-real-ip"];
  if (typeof realIp === "string" && realIp.trim().length > 0) {
    return realIp.trim();
  }
  return req?.socket?.remoteAddress || "unknown";
}

export function validateBaristaPayload(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) {
    return { ok: false, error: "Request body must be a JSON object." };
  }

  if (typeof body.prompt !== "string") {
    return { ok: false, error: "Field 'prompt' must be a string." };
  }

  const trimmedPrompt = body.prompt.trim();
  if (trimmedPrompt.length === 0) {
    return { ok: false, error: "Field 'prompt' cannot be empty." };
  }
  if (trimmedPrompt.length > MAX_PROMPT_LENGTH) {
    return {
      ok: false,
      error: `Field 'prompt' exceeds max length of ${MAX_PROMPT_LENGTH} characters.`
    };
  }

  let tasteProfile = null;
  if (body.tasteProfile !== undefined && body.tasteProfile !== null) {
    if (typeof body.tasteProfile !== "object" || Array.isArray(body.tasteProfile)) {
      return { ok: false, error: "Field 'tasteProfile' must be an object when provided." };
    }
    tasteProfile = body.tasteProfile;
  }

  let cafeCatalog = [];
  if (body.cafeCatalog !== undefined && body.cafeCatalog !== null) {
    if (!Array.isArray(body.cafeCatalog) || body.cafeCatalog.length > 50) {
      return { ok: false, error: "Field 'cafeCatalog' must be an array of at most 50 cafes." };
    }
    for (const item of body.cafeCatalog) {
      if (!item || typeof item !== "object" || typeof item.id !== "string" || typeof item.name !== "string") {
        return { ok: false, error: "Each cafeCatalog entry must include string 'id' and 'name'." };
      }
    }
    cafeCatalog = body.cafeCatalog;
  }

  return {
    ok: true,
    value: {
      prompt: trimmedPrompt,
      tasteProfile,
      cafeCatalog
    }
  };
}

export function validateReportPayload(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) {
    return { ok: false, error: "Request body must be a JSON object." };
  }
  if (typeof body.messageId !== "string" || body.messageId.trim().length === 0 || body.messageId.length > 128) {
    return { ok: false, error: "Field 'messageId' must be a non-empty string (<= 128 chars)." };
  }
  if (typeof body.reason !== "string" || !ALLOWED_REPORT_REASONS.includes(body.reason)) {
    return {
      ok: false,
      error: `Field 'reason' must be one of: ${ALLOWED_REPORT_REASONS.join(", ")}.`
    };
  }
  if (typeof body.timestamp !== "number" || !Number.isFinite(body.timestamp) || body.timestamp <= 0) {
    return { ok: false, error: "Field 'timestamp' must be a positive finite number." };
  }

  return {
    ok: true,
    value: {
      messageId: body.messageId.trim(),
      reason: body.reason,
      timestamp: body.timestamp
    }
  };
}

export function verifyAppIntegrity(headers = {}, env = process.env) {
  if (env.ENFORCE_APP_INTEGRITY !== "true") {
    return { ok: true, mode: "bypassed" };
  }

  const rawHeader = headers["x-app-integrity-token"] ?? headers["X-App-Integrity-Token"];
  if (typeof rawHeader !== "string" || rawHeader.trim().length < 16) {
    return { ok: false, error: "Missing or invalid X-App-Integrity-Token." };
  }

  const token = rawHeader.trim();
  const sharedSecret = env.APP_INTEGRITY_SHARED_SECRET;
  if (typeof sharedSecret === "string" && sharedSecret.length > 0) {
    const a = Buffer.from(token, "utf8");
    const b = Buffer.from(sharedSecret, "utf8");
    if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) {
      return { ok: false, error: "App integrity verification failed." };
    }
  }

  // Production hook: plug Google Play Integrity API server-side token decryption here.
  return { ok: true, mode: "enforced" };
}

export function checkSafetyModeration(text) {
  if (typeof text !== "string") {
    return { safe: false, reason: "Invalid text content." };
  }
  for (const pattern of BLOCKED_PATTERNS) {
    if (pattern.test(text)) {
      return { safe: false, reason: "Content violates safety moderation policy." };
    }
  }
  return { safe: true };
}

export function parseStrictBaristaJson(rawText, allowedCafeIds = null) {
  if (typeof rawText !== "string" || rawText.trim().length === 0) {
    throw new Error("Empty model response.");
  }

  const stripped = rawText
    .trim()
    .replace(/^```(?:json)?\s*/i, "")
    .replace(/\s*```$/i, "")
    .trim();

  const parsed = JSON.parse(stripped);
  if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
    throw new Error("Model response is not a JSON object.");
  }
  if (typeof parsed.reply !== "string" || parsed.reply.trim().length === 0) {
    throw new Error("Model response missing non-empty 'reply'.");
  }
  if (typeof parsed.recommendedDrink !== "string" || parsed.recommendedDrink.trim().length === 0) {
    throw new Error("Model response missing non-empty 'recommendedDrink'.");
  }
  if (!Array.isArray(parsed.matchedCafeIds)) {
    throw new Error("Model response missing 'matchedCafeIds' array.");
  }

  let ids = parsed.matchedCafeIds
    .filter((id) => typeof id === "string")
    .map((id) => id.trim())
    .filter((id) => id.length > 0);

  if (allowedCafeIds instanceof Set && allowedCafeIds.size > 0) {
    ids = ids.filter((id) => allowedCafeIds.has(id));
  }

  return {
    reply: parsed.reply.trim(),
    recommendedDrink: parsed.recommendedDrink.trim(),
    matchedCafeIds: Array.from(new Set(ids)).slice(0, 3)
  };
}
