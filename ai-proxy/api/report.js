import crypto from "node:crypto";
import {
  MAX_BODY_BYTES,
  SlidingWindowRateLimiter,
  extractClientIp,
  validateReportPayload,
  verifyFirebaseAuth
} from "../lib/guardrails.js";

const defaultLimiter = new SlidingWindowRateLimiter({
  maxRequests: Number(process.env.RATE_LIMIT_MAX_REQUESTS || 20),
  windowMs: Number(process.env.RATE_LIMIT_WINDOW_MS || 60_000),
  keyPrefix: "bq:rl:report:"
});

export function createReportHandler({
  rateLimiter = defaultLimiter,
  verifyAuthImpl = verifyFirebaseAuth,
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

    const parsed = validateReportPayload(req.body);
    if (!parsed.ok) {
      return res.status(400).json({ error: parsed.error });
    }

    const reportId = crypto.randomUUID();
    // Anonymized audit log only (no IP, no user identifiers, no prompt text)
    console.info(
      JSON.stringify({
        event: "ai_report",
        reportId,
        messageId: parsed.value.messageId,
        reason: parsed.value.reason,
        timestamp: parsed.value.timestamp
      })
    );

    return res.status(200).json({
      status: "received",
      reportId
    });
  };
}

export default createReportHandler();
