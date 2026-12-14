import { callGeminiBarista } from "../lib/gemini.js";
import {
  SlidingWindowRateLimiter,
  checkSafetyModeration,
  extractClientIp,
  parseStrictBaristaJson,
  validateBaristaPayload,
  verifyAppIntegrity
} from "../lib/guardrails.js";

const defaultLimiter = new SlidingWindowRateLimiter({
  maxRequests: Number(process.env.RATE_LIMIT_MAX_REQUESTS || 15),
  windowMs: Number(process.env.RATE_LIMIT_WINDOW_MS || 60_000)
});

export function createBaristaHandler({
  rateLimiter = defaultLimiter,
  callGeminiImpl = callGeminiBarista,
  env = process.env
} = {}) {
  return async function handler(req, res) {
    if (req.method !== "POST") {
      res.setHeader("Allow", "POST");
      return res.status(405).json({ error: "Method not allowed. Use POST." });
    }

    const clientIp = extractClientIp(req);
    const rate = rateLimiter.check(clientIp);
    if (!rate.allowed) {
      res.setHeader("Retry-After", String(rate.retryAfterSec));
      return res.status(429).json({
        error: "Rate limit exceeded. Please try again shortly.",
        retryAfterSec: rate.retryAfterSec
      });
    }

    const integrity = verifyAppIntegrity(req.headers, env);
    if (!integrity.ok) {
      return res.status(403).json({ error: integrity.error });
    }

    const parsed = validateBaristaPayload(req.body);
    if (!parsed.ok) {
      return res.status(400).json({ error: parsed.error });
    }

    const inputModeration = checkSafetyModeration(parsed.value.prompt);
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
        cafeCatalog: parsed.value.cafeCatalog,
        apiKey,
        model: env.GEMINI_MODEL || "gemini-3.5-flash-lite"
      });

      const allowedIds = new Set(parsed.value.cafeCatalog.map((c) => c.id));
      const strictResult = parseStrictBaristaJson(rawText, allowedIds);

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
