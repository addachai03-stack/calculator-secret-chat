const MODEL = "@cf/google/gemma-4-26b-a4b-it";
const SYSTEM_PROMPT = "You are the in-app AI Test Bot for Calculator Chat. Reply naturally in the language the user uses, especially Hindi or Hinglish. Be concise, helpful, and clear. You are a test assistant, not a real person. Do not claim access to the user's phone, contacts, files, or private chats. Do not ask for passwords, OTPs, API keys, or other secrets.";

const recentHits = new Map();
function cors(extra = {}) {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "POST, OPTIONS, GET",
    "Access-Control-Allow-Headers": "Content-Type",
    "Access-Control-Max-Age": "86400",
    ...extra,
  };
}
function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: cors({ "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" }),
  });
}
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors() });
    if (request.method === "GET" && url.pathname === "/") {
      return json({ service: "Calculator Chat AI Test Bot", status: "online", model: MODEL });
    }
    if (request.method !== "POST" || url.pathname !== "/api/chat") return json({ error: "Not found" }, 404);

    const ip = request.headers.get("CF-Connecting-IP") || "unknown";
    const now = Date.now();
    const hits = (recentHits.get(ip) || []).filter(t => now - t < 60000);
    if (hits.length >= 8) return json({ error: "Too many messages. Ek minute baad try karo." }, 429);
    hits.push(now);
    recentHits.set(ip, hits);

    let body;
    try { body = await request.json(); } catch { return json({ error: "Invalid JSON" }, 400); }
    if (!Array.isArray(body.messages) || body.messages.length < 1 || body.messages.length > 12) {
      return json({ error: "Messages must contain 1 to 12 items." }, 400);
    }
    const messages = [{ role: "system", content: SYSTEM_PROMPT }];
    for (const item of body.messages) {
      if (!item || !["user", "assistant"].includes(item.role) || typeof item.content !== "string") continue;
      const content = item.content.trim().slice(0, 1200);
      if (content) messages.push({ role: item.role, content });
    }
    if (messages.length < 2 || messages[messages.length - 1].role !== "user") {
      return json({ error: "A user message is required." }, 400);
    }
    if (!env.AI || typeof env.AI.run !== "function") return json({ error: "AI binding is not configured." }, 503);

    try {
      const result = await env.AI.run(MODEL, {
        messages,
        max_tokens: 320,
        temperature: 0.65,
        chat_template_kwargs: { enable_thinking: false },
      });
      const reply = (
        typeof result?.response === "string" ? result.response :
        typeof result?.choices?.[0]?.message?.content === "string" ? result.choices[0].message.content :
        typeof result?.result?.choices?.[0]?.message?.content === "string" ? result.result.choices[0].message.content :
        ""
      ).trim();
      if (!reply) {
        console.error("Workers AI returned an unrecognized response shape", JSON.stringify(result).slice(0, 1200));
        return json({ error: "AI returned an empty response." }, 502);
      }
      return json({ reply });
    } catch (error) {
      return json({ error: "AI request failed. Please retry.", detail: String(error?.message || "").slice(0, 180) }, 502);
    }
  },
};
