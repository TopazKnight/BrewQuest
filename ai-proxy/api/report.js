import crypto from "node:crypto";
import {
  SlidingWindowRateLimiter,
  extractClientIp,
  validateReportPayload
} from "../lib/guardrails.js";

const defaultLimiter = new SlidingWindowRateLimiter({
  maxRequests: Number(process.env.RATE_LIMIT_MAX_REQUESTS || 20),
  windowMs: Number(process.env.RATE_LIMIT_WINDOW_MS || 60_000)
});

export function createReportHandler({ rateLimiter = defaultLimiter } = {}) {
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
