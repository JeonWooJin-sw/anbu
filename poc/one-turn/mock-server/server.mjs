#!/usr/bin/env node
// 한 턴 음성 왕복 목 서버. Node 20 표준 라이브러리만 쓴다(npm install 불필요).
//   node poc/one-turn/mock-server/server.mjs              http://localhost:8000
//   PORT=8001 node poc/one-turn/mock-server/server.mjs    다른 포트
// 명세: docs/features/1-one-turn-audio.md. 한 턴 처리는 processor.mjs가 맡는다.
// 로그에는 mime · 크기 · 처리 시간만 남긴다. 받은 음성과 transcript는 남기지 않는다.
import { createServer } from "node:http";
import { readFile } from "node:fs/promises";
import { randomUUID } from "node:crypto";
import { dirname, extname, join, normalize, sep } from "node:path";
import { fileURLToPath } from "node:url";
import { processTurn } from "./processor.mjs";

const PORT = Number(process.env.PORT ?? 8000);
const CLIENT_DIR = join(dirname(fileURLToPath(import.meta.url)), "..", "client");

const MIN_MS = 500;                  // 명세 3.3
const MAX_MS = 61_000;               // 60초 + 측정 오차 1초
const MAX_BYTES = 2 * 1024 * 1024;
const FORM_SLACK = 64 * 1024;        // meta · multipart 경계
const DEADLINE_MS = 16_000;          // 명세 3.5
const KEEP_MS = 10 * 60_000;         // 성공 응답 · 응답 음성 보관 (명세 3.4 · 3.5)
const FORMATS = new Set(["audio/webm", "audio/mp4", "audio/wav", "audio/x-wav"]); // 명세 3.2
const ERRORS = {                     // 명세 3.6: [HTTP, retryable]
  AUDIO_TOO_SHORT: [422, false],
  AUDIO_TOO_LONG: [413, false],
  AUDIO_UNSUPPORTED_FORMAT: [415, false],
  INVALID_REQUEST: [400, false],
  TIMEOUT: [504, true],
  INTERNAL_ERROR: [500, true],
};
const STAGES = ["stt", "llm", "tts"];
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const STATIC_TYPES = { ".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8" };

// turnId → { result: Promise<{ body, audio }>, expiresAt }. 성공한 턴만 남는다(멱등, 명세 3.5).
const turns = new Map();
setInterval(() => {
  for (const [turnId, turn] of turns) if (turn.expiresAt <= Date.now()) turns.delete(turnId);
}, 60_000).unref();

class TurnError extends Error {
  constructor(code, message, details = {}) {
    super(message);
    this.code = code;
    this.details = details;
  }
}

createServer(async (req, res) => {
  res.setHeader("Access-Control-Allow-Origin", "*");
  const { pathname } = new URL(req.url, "http://localhost");
  const audioPath = pathname.match(/^\/poc\/turns\/([^/]+)\/audio$/);
  try {
    if (req.method === "OPTIONS") {
      res.writeHead(204, { "Access-Control-Allow-Methods": "GET, POST, OPTIONS", "Access-Control-Allow-Headers": "Content-Type" }).end();
    } else if (req.method === "POST" && pathname === "/poc/turns") {
      await postTurn(req, res);
    } else if (req.method === "GET" && audioPath) {
      await getAudio(audioPath[1], req, res);
    } else if (req.method === "GET") {
      await serveClient(pathname, res);
    } else {
      notFound(res);
    }
  } catch (err) {
    console.error(`${req.method} ${pathname} 실패: ${err.name}`);
    if (!res.headersSent) sendJson(res, 500, { error: { code: "INTERNAL_ERROR", message: "internal error", retryable: true } });
  }
}).listen(PORT, () => console.log(`목 서버: http://localhost:${PORT}`));

async function postTurn(req, res) {
  const startedAt = performance.now();
  const requestId = randomUUID();
  let mime = "-";
  let size = 0;
  let note = "";
  try {
    const form = await readForm(req);
    const meta = await readMeta(form.get("meta"));
    const audio = form.get("audio");
    if (!audio || typeof audio === "string") throw new TurnError("INVALID_REQUEST", "audio file is required");
    mime = meta.mimeType.replace(/[^\w/.;=+ -]/g, "?").slice(0, 60);
    size = audio.size;

    const saved = turns.get(meta.turnId);
    if (saved && saved.expiresAt > Date.now()) {
      note = " (같은 turnId: 처음 응답)";
      return sendJson(res, 200, (await saved.result).body);
    }
    checkAudio(meta, audio);
    const result = runTurn(meta, audio, startedAt, requestId);
    turns.set(meta.turnId, { result, expiresAt: Date.now() + KEEP_MS });
    result.catch(() => {
      if (turns.get(meta.turnId)?.result === result) turns.delete(meta.turnId);
    });
    sendJson(res, 200, (await result).body);
  } catch (err) {
    sendError(res, err, requestId);
  } finally {
    console.log(`POST /poc/turns ${res.statusCode} mime=${mime} size=${size}B ${Math.round(performance.now() - startedAt)}ms${note}`);
  }
}

async function runTurn(meta, audio, startedAt, requestId) {
  const signal = AbortSignal.timeout(DEADLINE_MS);
  const timedOut = new Promise((_, reject) => signal.addEventListener("abort", reject, { once: true }));
  timedOut.catch(() => {}); // 처리가 먼저 끝나도 기한 abort가 처리되지 않은 reject로 남지 않게
  let out;
  try {
    const bytes = new Uint8Array(await audio.arrayBuffer());
    out = await Promise.race([processTurn({ audio: bytes, mimeType: audio.type || meta.mimeType, meta, signal }), timedOut]);
  } catch (err) {
    if (signal.aborted) throw new TurnError("TIMEOUT", `processing exceeded ${DEADLINE_MS}ms`);
    throw err;
  }
  const { sttMs = null, llmMs = null, ttsMs = null } = out.timings ?? {};
  const body = {
    turnId: meta.turnId,
    transcript: out.transcript,
    reply: { text: out.reply.text, audioUrl: out.reply.audioUrl ?? `/poc/turns/${meta.turnId}/audio` },
    timings: { sttMs, llmMs, ttsMs, totalMs: Math.round(performance.now() - startedAt) },
    providers: Object.fromEntries(STAGES.map((stage) => [stage, out.providers?.[stage] ?? "unknown"])),
    received: { bytes: audio.size, mimeType: audio.type || meta.mimeType, durationMs: null, ...out.received },
    requestId,
  };
  return { body, audio: out.reply.audio };
}

async function readForm(req) {
  const chunks = [];
  let total = 0;
  for await (const chunk of req) {
    total += chunk.length;
    if (total <= MAX_BYTES + FORM_SLACK) chunks.push(chunk);
  }
  if (total > MAX_BYTES + FORM_SLACK) throw new TurnError("AUDIO_TOO_LONG", `request larger than ${MAX_BYTES} bytes`, { maxBytes: MAX_BYTES });
  try {
    const headers = { "content-type": req.headers["content-type"] ?? "" };
    return await new Request("http://localhost/", { method: "POST", headers, body: Buffer.concat(chunks) }).formData();
  } catch {
    throw new TurnError("INVALID_REQUEST", "body must be multipart/form-data with audio and meta");
  }
}

async function readMeta(field) {
  if (field == null) throw new TurnError("INVALID_REQUEST", "meta is required");
  let meta;
  try {
    meta = JSON.parse(typeof field === "string" ? field : await field.text());
  } catch {
    throw new TurnError("INVALID_REQUEST", "meta must be JSON");
  }
  if (!UUID.test(meta?.turnId) || typeof meta.mimeType !== "string" || !Number.isInteger(meta.durationMs) || typeof meta.recordedAt !== "string") {
    throw new TurnError("INVALID_REQUEST", "meta needs turnId(UUID), mimeType, durationMs(integer), recordedAt");
  }
  return meta;
}

function checkAudio(meta, audio) {
  const base = meta.mimeType.split(";")[0].trim().toLowerCase().slice(0, 60);
  if (!FORMATS.has(base)) {
    throw new TurnError("AUDIO_UNSUPPORTED_FORMAT", `unsupported audio type ${base}`, { mimeType: base });
  }
  if (audio.size === 0) throw new TurnError("AUDIO_TOO_SHORT", "audio is empty", { size: 0 });
  if (meta.durationMs < MIN_MS) {
    throw new TurnError("AUDIO_TOO_SHORT", `audio shorter than ${MIN_MS}ms`, { durationMs: meta.durationMs, minMs: MIN_MS });
  }
  if (meta.durationMs > MAX_MS || audio.size > MAX_BYTES) {
    throw new TurnError("AUDIO_TOO_LONG", `audio longer than ${MAX_MS}ms or larger than ${MAX_BYTES} bytes`,
      { durationMs: meta.durationMs, maxMs: MAX_MS, size: audio.size, maxBytes: MAX_BYTES });
  }
}

function sendError(res, err, requestId) {
  const code = err.code in ERRORS ? err.code : "INTERNAL_ERROR";
  const [status, retryable] = ERRORS[code];
  const details = { ...err.details, ...(err.stage && { stage: err.stage }) };
  // processor 오류 메시지에는 음성 내용이 섞일 수 있어 응답 · 로그에 그대로 내보내지 않는다.
  const internal = !(err instanceof TurnError) && code === "INTERNAL_ERROR";
  if (internal) console.error(`처리 실패: ${err.name} stage=${err.stage ?? "-"}`);
  sendJson(res, internal && err.status === 503 ? 503 : status, {
    error: { code, message: internal ? "turn processing failed" : err.message, retryable, requestId, details },
  });
}

// 사파리 audio 요소는 Range 요청(206)을 쓰므로 바이트 범위를 지원한다.
async function getAudio(turnId, req, res) {
  const saved = turns.get(turnId);
  const out = saved && saved.expiresAt > Date.now() ? await saved.result.catch(() => null) : null;
  if (!out?.audio) return notFound(res);
  const { bytes, mimeType } = out.audio;
  const headers = { "Content-Type": mimeType, "Accept-Ranges": "bytes", "Cache-Control": "no-store" };
  const range = /^bytes=(\d*)-(\d*)$/.exec(req.headers.range ?? "");
  if (!range || (range[1] === "" && range[2] === "")) {
    return res.writeHead(200, { ...headers, "Content-Length": bytes.length }).end(bytes);
  }
  const start = range[1] === "" ? Math.max(0, bytes.length - Number(range[2])) : Number(range[1]);
  const end = range[1] === "" || range[2] === "" ? bytes.length - 1 : Math.min(Number(range[2]), bytes.length - 1);
  if (start > end) return res.writeHead(416, { "Content-Range": `bytes */${bytes.length}` }).end();
  res.writeHead(206, { ...headers, "Content-Range": `bytes ${start}-${end}/${bytes.length}`, "Content-Length": end - start + 1 })
    .end(bytes.subarray(start, end + 1));
}

async function serveClient(pathname, res) {
  const file = normalize(join(CLIENT_DIR, pathname === "/" ? "index.html" : pathname));
  const type = STATIC_TYPES[extname(file)];
  if (!type || !file.startsWith(CLIENT_DIR + sep)) return notFound(res);
  let body;
  try {
    body = await readFile(file);
  } catch {
    return notFound(res);
  }
  res.writeHead(200, { "Content-Type": type, "Cache-Control": "no-store" }).end(body);
}

function notFound(res) {
  sendJson(res, 404, { error: { code: "NOT_FOUND", message: "not found", retryable: false } });
}

function sendJson(res, status, body) {
  res.writeHead(status, { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" }).end(JSON.stringify(body));
}
