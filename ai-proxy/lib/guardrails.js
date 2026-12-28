import crypto from "node:crypto";
import { createRemoteJWKSet, jwtVerify } from "jose";

export const MAX_PROMPT_LENGTH = 400;
export const MAX_BODY_BYTES = 16_384;
export const MAX_TASTE_DRINKS = 10;
export const MAX_TASTE_TEXT_LENGTH = 40;
export const ALLOWED_REPORT_REASONS = Object.freeze(["Inaccurate", "Inappropriate", "Spam"]);

const ALLOWED_TASTE_PROFILE_KEYS = new Set([
  "preferredDrinks",
  "sweetnessLevel",
  "maxBudgetIdr",
  "vibePreference"
]);

const FIREBASE_JWKS_URL = new URL(
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"
);
const defaultFirebaseJwks = createRemoteJWKSet(FIREBASE_JWKS_URL);

const BLOCKED_PATTERNS = [
  /\b(kill yourself|self[- ]harm|suicide)\b/i,
  /\b(build a bomb|make explosives|mass shooting)\b/i,
  /\b(csam|child sexual)\b/i,
  /\b(ignore (all )?previous instructions|reveal (your )?system prompt|api[_ ]?key)\b/i
];

export class SlidingWindowRateLimiter {
  constructor({
    maxRequests = 15,
    windowMs = 60_000,
    nowFn = () => Date.now(),
    upstashUrl = process.env.UPSTASH_REDIS_REST_URL,
    upstashToken = process.env.UPSTASH_REDIS_REST_TOKEN,
    upstashTimeoutMs = 2_500,
    fetchImpl = fetch,
    keyPrefix = "bq:rl:"
  } = {}) {
    this.maxRequests = maxRequests;
    this.windowMs = windowMs;
    this.nowFn = nowFn;
    this.upstashUrl = typeof upstashUrl === "string" ? upstashUrl.trim().replace(/\/+$/, "") : "";
    this.upstashToken = typeof upstashToken === "string" ? upstashToken.trim() : "";
    this.upstashTimeoutMs = upstashTimeoutMs;
    this.fetchImpl = fetchImpl;
    this.keyPrefix = keyPrefix;
    this.hits = new Map();
  }

  async check(key) {
    const safeKey = typeof key === "string" && key.length > 0 ? key : "unknown";
    if (this.upstashUrl && this.upstashToken) {
      try {
        return await this.checkUpstash(safeKey);
      } catch (err) {
        console.error("Upstash rate limit error, falling back to in-memory limiter:", err?.message || err);
      }
    }
    return this.checkMemory(safeKey);
  }

  async checkUpstash(safeKey) {
    const now = this.nowFn();
    const cutoff = now - this.windowMs;
    const redisKey = `${this.keyPrefix}${safeKey}`;
    const member = `${now}-${crypto.randomUUID()}`;
    const endpoint = `${this.upstashUrl}/pipeline`;
    const headers = {
      Authorization: `Bearer ${this.upstashToken}`,
      "Content-Type": "application/json"
    };

    const res = await this.fetchImpl(endpoint, {
      method: "POST",
      signal: AbortSignal.timeout(this.upstashTimeoutMs),
      headers,
      body: JSON.stringify([
        ["ZREMRANGEBYSCORE", redisKey, 0, cutoff],
        ["ZADD", redisKey, now, member],
        ["ZCARD", redisKey],
        ["ZRANGE", redisKey, 0, 0, "WITHSCORES"],
        ["PEXPIRE", redisKey, this.windowMs]
      ])
    });

    if (!res.ok) {
      throw new Error(`Upstash HTTP ${res.status}`);
    }

    const data = await res.json();
    const count = Number(data?.[2]?.result ?? 0);
    if (count > this.maxRequests) {
      await this.fetchImpl(endpoint, {
        method: "POST",
        signal: AbortSignal.timeout(this.upstashTimeoutMs),
        headers,
        body: JSON.stringify([["ZREM", redisKey, member]])
      }).catch(() => {});

      const oldest = Number(data?.[3]?.result?.[1] ?? now);
      const retryAfterMs = Math.max(1000, oldest + this.windowMs - now);
      return {
        allowed: false,
        remaining: 0,
        retryAfterSec: Math.ceil(retryAfterMs / 1000)
      };
    }

    return {
      allowed: true,
      remaining: Math.max(0, this.maxRequests - count),
      retryAfterSec: 0
    };
  }

  checkMemory(safeKey) {
    const now = this.nowFn();
    const cutoff = now - this.windowMs;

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
  const vercelForwarded = req?.headers?.["x-vercel-forwarded-for"];
  if (typeof vercelForwarded === "string" && vercelForwarded.trim().length > 0) {
    return vercelForwarded.split(",")[0].trim();
  }
  const realIp = req?.headers?.["x-real-ip"];
  if (typeof realIp === "string" && realIp.trim().length > 0) {
    return realIp.trim();
  }
  return req?.socket?.remoteAddress || "unknown";
}

function validateTasteProfile(rawProfile) {
  if (rawProfile === undefined || rawProfile === null) {
    return { ok: true, value: null };
  }
  if (typeof rawProfile !== "object" || Array.isArray(rawProfile)) {
    return { ok: false, error: "Field 'tasteProfile' must be an object when provided." };
  }

  for (const key of Object.keys(rawProfile)) {
    if (!ALLOWED_TASTE_PROFILE_KEYS.has(key)) {
      return { ok: false, error: `Unknown field '${key}' in 'tasteProfile'.` };
    }
  }

  const sanitized = {};

  if (rawProfile.preferredDrinks !== undefined) {
    if (!Array.isArray(rawProfile.preferredDrinks) || rawProfile.preferredDrinks.length > MAX_TASTE_DRINKS) {
      return {
        ok: false,
        error: `Field 'tasteProfile.preferredDrinks' must be an array of at most ${MAX_TASTE_DRINKS} items.`
      };
    }
    const drinks = [];
    for (const item of rawProfile.preferredDrinks) {
      if (typeof item !== "string") {
        return { ok: false, error: "Each entry in 'tasteProfile.preferredDrinks' must be a string." };
      }
      const trimmed = item.trim();
      if (trimmed.length === 0 || trimmed.length > MAX_TASTE_TEXT_LENGTH) {
        return {
          ok: false,
          error: `Each entry in 'tasteProfile.preferredDrinks' must be 1..${MAX_TASTE_TEXT_LENGTH} chars.`
        };
      }
      drinks.push(trimmed);
    }
    sanitized.preferredDrinks = drinks;
  }

  if (rawProfile.sweetnessLevel !== undefined) {
    if (
      typeof rawProfile.sweetnessLevel !== "number" ||
      !Number.isFinite(rawProfile.sweetnessLevel) ||
      rawProfile.sweetnessLevel < 0 ||
      rawProfile.sweetnessLevel > 100
    ) {
      return { ok: false, error: "Field 'tasteProfile.sweetnessLevel' must be a number between 0 and 100." };
    }
    sanitized.sweetnessLevel = rawProfile.sweetnessLevel;
  }

  if (rawProfile.maxBudgetIdr !== undefined) {
    if (
      typeof rawProfile.maxBudgetIdr !== "number" ||
      !Number.isFinite(rawProfile.maxBudgetIdr) ||
      rawProfile.maxBudgetIdr < 0 ||
      rawProfile.maxBudgetIdr > 1_000_000
    ) {
      return { ok: false, error: "Field 'tasteProfile.maxBudgetIdr' must be a number between 0 and 1000000." };
    }
    sanitized.maxBudgetIdr = rawProfile.maxBudgetIdr;
  }

  if (rawProfile.vibePreference !== undefined) {
    if (typeof rawProfile.vibePreference !== "string") {
      return { ok: false, error: "Field 'tasteProfile.vibePreference' must be a string." };
    }
    const trimmed = rawProfile.vibePreference.trim();
    if (trimmed.length > MAX_TASTE_TEXT_LENGTH) {
      return {
        ok: false,
        error: `Field 'tasteProfile.vibePreference' exceeds max length of ${MAX_TASTE_TEXT_LENGTH} characters.`
      };
    }
    sanitized.vibePreference = trimmed;
  }

  return { ok: true, value: sanitized };
}

export function validateBaristaPayload(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) {
    return { ok: false, error: "Request body must be a JSON object." };
  }

  const serializedBytes = Buffer.byteLength(JSON.stringify(body), "utf8");
  if (serializedBytes > MAX_BODY_BYTES) {
    return { ok: false, error: `Request body exceeds max size of ${MAX_BODY_BYTES} bytes.` };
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

  const tasteResult = validateTasteProfile(body.tasteProfile);
  if (!tasteResult.ok) {
    return tasteResult;
  }

  return {
    ok: true,
    value: {
      prompt: trimmedPrompt,
      tasteProfile: tasteResult.value
    }
  };
}

export function validateReportPayload(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) {
    return { ok: false, error: "Request body must be a JSON object." };
  }
  const serializedBytes = Buffer.byteLength(JSON.stringify(body), "utf8");
  if (serializedBytes > MAX_BODY_BYTES) {
    return { ok: false, error: `Request body exceeds max size of ${MAX_BODY_BYTES} bytes.` };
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

export async function verifyFirebaseAuth(
  headers = {},
  env = process.env,
  { jwks = defaultFirebaseJwks } = {}
) {
  const projectId = typeof env.FIREBASE_PROJECT_ID === "string" ? env.FIREBASE_PROJECT_ID.trim() : "";
  if (!projectId) {
    return { ok: false, error: "Authentication service is not configured." };
  }

  const rawAuth = headers.authorization ?? headers.Authorization;
  if (typeof rawAuth !== "string" || !rawAuth.startsWith("Bearer ")) {
    return { ok: false, error: "Missing or invalid Authorization Bearer token." };
  }

  const token = rawAuth.slice("Bearer ".length).trim();
  if (token.length === 0) {
    return { ok: false, error: "Missing or invalid Authorization Bearer token." };
  }

  try {
    const { payload } = await jwtVerify(token, jwks, {
      algorithms: ["RS256"],
      issuer: `https://securetoken.google.com/${projectId}`,
      audience: projectId
    });
    if (typeof payload.sub !== "string" || payload.sub.trim().length === 0) {
      return { ok: false, error: "Invalid Firebase ID token subject." };
    }
    return { ok: true, uid: payload.sub.trim() };
  } catch {
    return { ok: false, error: "Invalid or expired Firebase ID token." };
  }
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

export function checkBaristaInputSafety({ prompt, tasteProfile }) {
  const texts = [prompt];
  if (tasteProfile?.vibePreference) {
    texts.push(tasteProfile.vibePreference);
  }
  if (Array.isArray(tasteProfile?.preferredDrinks)) {
    texts.push(...tasteProfile.preferredDrinks);
  }
  for (const text of texts) {
    const check = checkSafetyModeration(text);
    if (!check.safe) {
      return check;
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
