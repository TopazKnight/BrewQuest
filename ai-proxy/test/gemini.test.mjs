import test from "node:test";
import assert from "node:assert/strict";
import { callGeminiBarista } from "../lib/gemini.js";
import { createBaristaHandler } from "../api/barista.js";
import { SlidingWindowRateLimiter } from "../lib/guardrails.js";

test("callGeminiBarista throws on HTTP 500", async () => {
  await assert.rejects(
    () =>
      callGeminiBarista({
        prompt: "Matcha in Jakarta",
        tasteProfile: {},
        cafeCatalog: [],
        apiKey: "test-key",
        fetchImpl: async () => ({
          ok: false,
          status: 500,
          text: async () => "Internal Server Error"
        })
      }),
    /Gemini API HTTP 500/
  );
});

test("callGeminiBarista throws on empty candidates", async () => {
  await assert.rejects(
    () =>
      callGeminiBarista({
        prompt: "Matcha in Jakarta",
        tasteProfile: {},
        cafeCatalog: [],
        apiKey: "test-key",
        fetchImpl: async () => ({
          ok: true,
          status: 200,
          json: async () => ({ candidates: [] })
        })
      }),
    /no text candidate/
  );
});

test("callGeminiBarista passes an AbortSignal timeout and propagates abort to 502 in barista handler", async () => {
  let receivedSignal = null;

  await assert.rejects(
    () =>
      callGeminiBarista({
        prompt: "Matcha in Jakarta",
        tasteProfile: {},
        cafeCatalog: [],
        apiKey: "test-key",
        timeoutMs: 25,
        fetchImpl: async (_url, opts) => {
          receivedSignal = opts.signal;
          return await new Promise((_resolve, reject) => {
            opts.signal.addEventListener("abort", () => reject(opts.signal.reason));
          });
        }
      }),
    (err) => err?.name === "TimeoutError" || err?.name === "AbortError"
  );

  assert.ok(receivedSignal instanceof AbortSignal);

  const handler = createBaristaHandler({
    rateLimiter: new SlidingWindowRateLimiter({
      maxRequests: 5,
      windowMs: 60_000,
      upstashUrl: "",
      upstashToken: ""
    }),
    env: { GEMINI_API_KEY: "test-key", FIREBASE_PROJECT_ID: "brewquest-791f7" },
    verifyAuthImpl: async () => ({ ok: true, uid: "uid-1" }),
    callGeminiImpl: (args) =>
      callGeminiBarista({
        ...args,
        timeoutMs: 20,
        fetchImpl: async (_url, opts) =>
          await new Promise((_resolve, reject) => {
            opts.signal.addEventListener("abort", () => reject(opts.signal.reason));
          })
      })
  });

  const res = {
    statusCode: 200,
    headers: {},
    body: null,
    setHeader(k, v) {
      this.headers[k] = v;
    },
    status(code) {
      this.statusCode = code;
      return this;
    },
    json(payload) {
      this.body = payload;
      return this;
    }
  };

  await handler(
    {
      method: "POST",
      headers: { "x-real-ip": "10.0.0.5", authorization: "Bearer valid" },
      body: { prompt: "Quiet matcha cafe" }
    },
    res
  );
  assert.equal(res.statusCode, 502);
});

test("callGeminiBarista instructs model to prioritize userPrompt over tasteProfile", async () => {
  let sentBody = null;
  const text = await callGeminiBarista({
    prompt: "Kopi",
    tasteProfile: { preferredDrinks: ["Ceremonial Matcha"] },
    cafeCatalog: [],
    apiKey: "test-key",
    fetchImpl: async (_url, opts) => {
      sentBody = JSON.parse(opts.body);
      return {
        ok: true,
        status: 200,
        json: async () => ({
          candidates: [
            {
              content: {
                parts: [
                  {
                    text: JSON.stringify({
                      reply: "Try Kopi Aksara Menteng.",
                      recommendedDrink: "Gayo Manual Brew V60",
                      matchedCafeIds: ["jkt-menteng-roastery"]
                    })
                  }
                ]
              }
            }
          ]
        })
      };
    }
  });

  assert.ok(text.includes("Kopi Aksara Menteng"));
  const instruction = sentBody.systemInstruction.parts[0].text;
  assert.match(instruction, /prioritize userPrompt/i);
  assert.match(instruction, /kopi/i);
});
