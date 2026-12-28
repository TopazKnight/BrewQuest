import fs from "node:fs";
import { callGeminiBarista } from "../lib/gemini.js";
import {
  MAX_BODY_BYTES,
  SlidingWindowRateLimiter,
  checkBaristaInputSafety,
  checkSafetyModeration,
  extractClientIp,
  parseStrictBaristaJson,
  validateBaristaPayload,
  verifyFirebaseAuth
} from "../lib/guardrails.js";

const SERVER_CAFE_CATALOG = Object.freeze(
  JSON.parse(fs.readFileSync(new URL("../lib/cafes.json", import.meta.url), "utf8"))
);
const SERVER_CAFE_IDS = new Set(SERVER_CAFE_CATALOG.map((c) => c.id));

const defaultLimiter = new SlidingWindowRateLimiter({
  maxRequests: Number(process.env.RATE_LIMIT_MAX_REQUESTS || 15),
  windowMs: Number(process.env.RATE_LIMIT_WINDOW_MS || 60_000),
  keyPrefix: "bq:rl:barista:"
});

export function createBaristaHandler({
  rateLimiter = defaultLimiter,
  verifyAuthImpl = verifyFirebaseAuth,
  callGeminiImpl = callGeminiBarista,
  env = process.env
} = {}) {
  return async function handler(req, res) {
    if (req.method !== "POST") {
      res.setHeader("Allow", "POST");
      return res.status(405).json({ error: "Method not allowed. Use POST." });
    }

    const clientIp = extractClientIp(req);
    const rate = await rateLimiter.check(clientIp);
    if (!rate.allowed) {
      res.setHeader("Retry-After", String(rate.retryAfterSec));
      return res.status(429).json({
        error: "Rate limit exceeded. Please try again shortly.",
        retryAfterSec: rate.retryAfterSec
      });
    }

    const auth = await verifyAuthImpl(req.headers, env);
    if (!auth.ok) {
      return res.status(401).json({ error: auth.error });
    }

    const contentLength = Number(req.headers?.["content-length"] ?? 0);
    if (Number.isFinite(contentLength) && contentLength > MAX_BODY_BYTES) {
      return res.status(413).json({ error: `Request body exceeds max size of ${MAX_BODY_BYTES} bytes.` });
    }

    const parsed = validateBaristaPayload(req.body);
    if (!parsed.ok) {
      return res.status(400).json({ error: parsed.error });
    }

    const inputModeration = checkBaristaInputSafety(parsed.value);
    if (!inputModeration.safe) {
      return res.status(422).json({ error: inputModeration.reason });
    }

    const apiKey = env.GEMINI_API_KEY;
    if (!apiKey || apiKey === "your_gemini_api_key_here") {
      return res.status(503).json({ error: "AI Barista service is not configured." });
    }

    try {
      const rawText = await callGeminiImpl({
        prompt: parsed.value.prompt,
        tasteProfile: parsed.value.tasteProfile,
        cafeCatalog: SERVER_CAFE_CATALOG,
        apiKey,
        model: env.GEMINI_MODEL || "gemini-3.5-flash-lite"
      });

      const strictResult = parseStrictBaristaJson(rawText, SERVER_CAFE_IDS);

      const outputModeration = checkSafetyModeration(`${strictResult.reply} ${strictResult.recommendedDrink}`);
      if (!outputModeration.safe) {
        return res.status(422).json({ error: "Generated recommendation failed safety check." });
      }

      return res.status(200).json(strictResult);
    } catch (err) {
      console.error("Barista proxy error:", err?.message || err);
      return res.status(502).json({ error: "Failed to generate barista recommendation." });
    }
  };
}

export default createBaristaHandler();
