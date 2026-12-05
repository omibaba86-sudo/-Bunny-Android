const http = require("node:http");

const PORT = Number(process.env.PORT || 3000);
const FAL_KEY = process.env.FAL_KEY || "";
const BUNNY_API_TOKEN = process.env.BUNNY_API_TOKEN || "";
const MODEL = "minimax/h3-max/text-to-video";\n// Optional fixed avatar reference image URL (HTTPS). Configure as Render env AVATAR_REFERENCE_URL.
const QUEUE = "https://queue.fal.run";
const MAX_WAIT_MS = 270000;
const POLL_MS = 4000;
const PRICE_NOTE = "6-second 480P clip; fal pricing varies by model/account.";

function json(res, status, body) {
  res.writeHead(status, { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" });
  res.end(JSON.stringify(body));
}
function auth(req) {
  const supplied = req.headers["x-bunny-token"] || "";
  return BUNNY_API_TOKEN.length >= 24 && supplied.length === BUNNY_API_TOKEN.length &&
    require("crypto").timingSafeEqual(Buffer.from(supplied), Buffer.from(BUNNY_API_TOKEN));
}
function makePrompt(topic, style, language) {
  return [
    "Create a polished vertical 9:16 cinematic social-media reel, exactly 6 seconds. Use a recurring recognizable lead avatar: cute premium anthropomorphic white bunny with soft cream-white fur, expressive large warm brown eyes, small pink nose, upright ears with blush-pink inner fur, subtle rose-gold accessories, and a neat pastel lavender jacket. Preserve this character design and proportions throughout the clip. If an image reference is supplied, treat it as the exact character identity and match it closely.",
    "Topic: " + topic + ".",
    "Style: " + style + ".",
    "Create a premium stylized 3D animated anthropomorphic animal story, matching viral cinematic animal reels: expressive animal characters with human-like posture and gestures, luxurious detailed outfits, emotional facial acting, rich upscale interiors, cinematic depth of field, smooth camera movement, polished family-friendly animation. Keep the lead avatar species, fur color, hairstyle, outfit palette and facial features consistent throughout this single clip. Make the story action clear and visually engaging; avoid still-image slideshow.",
    "Audio: natural-sounding spoken " + language + " voiceover relevant to the topic, with subtle suitable background music; avoid other spoken languages.",
    "Do not add logos, watermarks, subtitles with misspelled text, or UI elements."
  ].join(" ");
}
async function falFetch(url, options = {}) {
  const headers = { "Authorization": "Key " + FAL_KEY };
  for (const [name, value] of Object.entries(options.headers || {})) {
    if (value !== undefined && value !== null) headers[name] = value;
  }
  if (options.method === "POST" && options.body !== undefined) headers["Content-Type"] = "application/json";
  return fetch(url, { ...options, headers });
}
async function generate(topic, style, language) {
  const submit = await falFetch(QUEUE + "/" + MODEL, {
    method: "POST",
    body: JSON.stringify({
      prompt: makePrompt(topic, style, language),\n      ...(process.env.AVATAR_REFERENCE_URL && process.env.AVATAR_REFERENCE_URL.startsWith("https://") ? { image_url: process.env.AVATAR_REFERENCE_URL } : {}),
      aspect_ratio: "9:16",
      resolution: "480P",
      duration: 6,
      prompt_expansion_mode: "balanced"
    })
  });
  const submitted = await submit.json().catch(() => ({}));
  if (!submit.ok) {
    const e = new Error(submitted.detail || submitted.message || "fal submit failed");
    e.status = submit.status === 429 ? 429 : 502;
    throw e;
  }
  const id = submitted.request_id;
  if (!id) throw new Error("fal did not return request_id");

  const started = Date.now();
  while (Date.now() - started < MAX_WAIT_MS) {
    await new Promise(resolve => setTimeout(resolve, POLL_MS));
    const statusRes = await falFetch(QUEUE + "/" + MODEL + "/requests/" + encodeURIComponent(id) + "/status");
    const status = await statusRes.json().catch(() => ({}));
    if (!statusRes.ok) throw new Error(status.detail || "fal status check failed");
    if (status.status === "FAILED") throw new Error(status.error || status.detail || "fal video generation failed");
    if (status.status === "COMPLETED") {
      const resultRes = await falFetch(QUEUE + "/" + MODEL + "/requests/" + encodeURIComponent(id));
      const result = await resultRes.json().catch(() => ({}));
      if (!resultRes.ok) throw new Error("fal result fetch failed");
      const videoUrl = result.video && result.video.url;
      if (!videoUrl || !videoUrl.startsWith("https://")) throw new Error("fal result has no HTTPS video URL");
      return { video_url: videoUrl, request_id: id, duration_seconds: 6, resolution: "480P", cost_note: PRICE_NOTE };
    }
  }
  const e = new Error("Video generation is still queued; retry after a short wait.");
  e.status = 504;
  throw e;
}
const server = http.createServer((req, res) => {
  let pathname = "/";
  try { pathname = new URL(req.url || "/", "http://localhost").pathname; pathname = pathname.replace(/\/+$/, "") || "/"; } catch (_) {}
  if (req.method === "GET" && (pathname === "/" || pathname === "/health")) {\n    const missing = [];\n    if (!FAL_KEY) missing.push("FAL_KEY");\n    if (BUNNY_API_TOKEN.length < 24) missing.push("BUNNY_API_TOKEN (minimum 24 characters)");\n    return json(res, 200, { ok: true, ready: missing.length === 0, service: "Bunny-AI fal video backend", provider: "fal.ai", model: MODEL, configured: { fal_key: Boolean(FAL_KEY), bunny_token: BUNNY_API_TOKEN.length >= 24 }, missing, health: "/health", generate: "POST /generate-daily-reel" });\n  }
  if (req.method !== "POST" || pathname !== "/generate-daily-reel") return json(res, 404, { error: "Not found" });
  if (!FAL_KEY || !BUNNY_API_TOKEN) return json(res, 503, { error: "Server secrets are not configured" });
  if (!auth(req)) return json(res, 401, { error: "Unauthorized" });

  let raw = "";
  let tooLarge = false;
  req.on("data", chunk => {
    if (tooLarge) return;
    if (Buffer.byteLength(raw, "utf8") + chunk.length > 12000) {
      tooLarge = true;
      raw = "";
      return;
    }
    raw += chunk;
  });
  req.on("end", async () => {
    if (tooLarge) return json(res, 413, { error: "Request body exceeds 12 KB limit" });
    try {
      const body = JSON.parse(raw || "{}");
      const topic = String(body.topic || "").trim().slice(0, 500);
      if (topic.length < 3) return json(res, 400, { error: "Topic must contain at least 3 characters" });
      const style = String(body.style || "emotional cinematic").trim().slice(0, 100) || "emotional cinematic";
      const language = String(body.language || "Marathi").trim().slice(0, 40) || "Marathi";
      const result = await generate(topic, style, language);
      return json(res, 200, result);
    } catch (e) {
      console.error("reel generation error:", e.message);
      return json(res, e.status || 502, { error: e.message || "Generation failed" });
    }
  });
});
server.listen(PORT, "0.0.0.0", () => console.log("Bunny fal backend listening on " + PORT));
