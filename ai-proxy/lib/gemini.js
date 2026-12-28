const DEFAULT_MODEL = "gemini-3.5-flash-lite";
const DEFAULT_TIMEOUT_MS = 8_000;

export async function callGeminiBarista({
  prompt,
  tasteProfile,
  cafeCatalog = [],
  apiKey,
  model = DEFAULT_MODEL,
  timeoutMs = DEFAULT_TIMEOUT_MS,
  fetchImpl = fetch
}) {
  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;

  const systemInstruction = [
    "You are BrewQuest AI Barista, a friendly Indonesian specialty coffee & matcha guide.",
    "Always reply ONLY with valid JSON matching the schema: { reply, recommendedDrink, matchedCafeIds }.",
    "Always prioritize userPrompt (including Indonesian terms like 'kopi' = coffee and 'teh' = tea) over tasteProfile when they conflict; only use tasteProfile for preferences not specified in userPrompt or as a tie-breaker.",
    "Keep 'reply' concise (2-4 sentences), helpful, and grounded ONLY in the provided cafeCatalog.",
    "Set 'matchedCafeIds' to 1-3 exact 'id' strings from cafeCatalog that best match the user's request."
  ].join(" ");

  const userContext = {
    userPrompt: prompt,
    tasteProfile: tasteProfile || {},
    cafeCatalog: cafeCatalog.slice(0, 25)
  };

  const response = await fetchImpl(endpoint, {
    method: "POST",
    signal: AbortSignal.timeout(timeoutMs),
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": apiKey
    },
    body: JSON.stringify({
      systemInstruction: {
        parts: [{ text: systemInstruction }]
      },
      contents: [
        {
          role: "user",
          parts: [{ text: JSON.stringify(userContext) }]
        }
      ],
      generationConfig: {
        temperature: 0.5,
        maxOutputTokens: 350,
        responseMimeType: "application/json",
        responseSchema: {
          type: "OBJECT",
          properties: {
            reply: { type: "STRING" },
            recommendedDrink: { type: "STRING" },
            matchedCafeIds: {
              type: "ARRAY",
              items: { type: "STRING" }
            }
          },
          required: ["reply", "recommendedDrink", "matchedCafeIds"]
        }
      }
    })
  });

  if (!response.ok) {
    const errText = await response.text().catch(() => "");
    throw new Error(`Gemini API HTTP ${response.status}: ${errText.slice(0, 200)}`);
  }

  const data = await response.json();
  const text = data?.candidates?.[0]?.content?.parts?.[0]?.text;
  if (typeof text !== "string" || text.trim().length === 0) {
    throw new Error("Gemini API returned no text candidate.");
  }

  return text;
}
