/**
 * Gemini Intent Detection Service
 *
 * Parses a voice transcript into a structured intent using Gemini Flash,
 * so the assistant can navigate, add/remove items, and respond naturally.
 */

const GEMINI_API_KEY = import.meta.env.VITE_GEMINI_API_KEY as string;
const ENDPOINT = `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${GEMINI_API_KEY}`;

export type IntentType =
  | 'NAVIGATE'
  | 'ADD_TO_CART'
  | 'REMOVE_FROM_CART'
  | 'SEARCH'
  | 'VIEW_CART'
  | 'CHECKOUT'
  | 'GENERAL';

export interface Intent {
  intent: IntentType;
  target?: string;   // For NAVIGATE: page name. For CART ops: product name. For SEARCH: query.
  response: string;  // What the assistant should say out loud
}

const SYSTEM_PROMPT = `You are VoiceNova, an AI assistant built into a voice-powered e-commerce app.
Your job is to parse the user's spoken command into a structured JSON action.

Available intents:
- NAVIGATE    → Navigate to a page. Targets: "home", "cart", "checkout", "tracking", "electronics", "apparel", "accessories"
- ADD_TO_CART  → Add a product to cart. Target: exact product keyword the user mentioned.
- REMOVE_FROM_CART → Remove a product from cart. Target: product keyword.
- VIEW_CART   → User wants to see their cart.
- CHECKOUT    → User wants to proceed to checkout / pay.
- SEARCH      → User wants to search for products. Target: their search query.
- GENERAL     → Any question or chat that doesn't fit the above.

Rules:
1. Return ONLY valid JSON — no markdown fences, no explanation.
2. Keep "response" short and friendly (under 15 words).
3. Infer intent from context — e.g. "show me headphones" → SEARCH target="headphones".
4. For page navigation, map synonyms: "home page" → home, "my cart" → cart, "buy" → checkout.

Example outputs:
{"intent":"NAVIGATE","target":"electronics","response":"Opening Electronics for you!"}
{"intent":"ADD_TO_CART","target":"iPhone","response":"Adding iPhone to your cart!"}
{"intent":"VIEW_CART","response":"Here's your cart!"}
{"intent":"CHECKOUT","response":"Let's get you checked out!"}
{"intent":"SEARCH","target":"wireless earbuds","response":"Searching for wireless earbuds!"}
{"intent":"NAVIGATE","target":"home","response":"Taking you home!"}
{"intent":"GENERAL","response":"I can help you shop, navigate, or search for products!"}
`;

export async function detectIntent(transcript: string): Promise<Intent> {
  const res = await fetch(ENDPOINT, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      contents: [
        {
          parts: [
            {
              text: `${SYSTEM_PROMPT}\n\nUser said: "${transcript}"\n\nRespond with JSON only:`,
            },
          ],
        },
      ],
      generationConfig: {
        temperature: 0.1,
        maxOutputTokens: 120,
        responseMimeType: 'application/json',
      },
    }),
  });

  if (!res.ok) {
    const err = await res.text();
    throw new Error(`Gemini API error ${res.status}: ${err}`);
  }

  const data = await res.json();
  const raw: string = data.candidates?.[0]?.content?.parts?.[0]?.text ?? '{}';

  // Strip any accidental markdown fences
  const cleaned = raw.replace(/```json\n?/g, '').replace(/```\n?/g, '').trim();
  return JSON.parse(cleaned) as Intent;
}
