// 서버 호출은 이 파일에만 둔다. 녹음 · 재생 · 화면 코드는 서버 주소와 응답 모양을 모른다.
// 지금은 PoC 명세(docs/features/1-one-turn-audio.md)의 POST /poc/turns 한 번으로 한 턴이 끝난다.
// 계약 v1(v4 4.4 WAIT/READY 폴링)이 나오면 이 파일만 바꾸고, sendTurn이 돌려주는 모양은 그대로 둔다.

export const LIMITS = { minMs: 500, maxMs: 60_000 }; // 명세 3.3
const CLIENT_TIMEOUT_MS = 20_000; // 명세 3.5

export const ErrorCode = Object.freeze({
  AUDIO_TOO_SHORT: "AUDIO_TOO_SHORT",
  AUDIO_TOO_LONG: "AUDIO_TOO_LONG",
  AUDIO_UNSUPPORTED_FORMAT: "AUDIO_UNSUPPORTED_FORMAT",
  INVALID_REQUEST: "INVALID_REQUEST",
  TIMEOUT: "TIMEOUT",
  INTERNAL_ERROR: "INTERNAL_ERROR",
  NETWORK_ERROR: "NETWORK_ERROR", // 클라이언트 전용: 서버에 닿지 못했다
});

export class TurnError extends Error {
  constructor(code, message, retryable) {
    super(message);
    this.code = code;
    this.retryable = retryable;
  }
}

// ?server=http://localhost:8080 처럼 출처(스킴 · 호스트 · 포트)만 준다. 없으면 이 페이지와 같은 출처.
export const server = (() => {
  try {
    return new URL(new URLSearchParams(location.search).get("server") || location.origin).origin;
  } catch {
    return location.origin;
  }
})();

// recording: recorder.js의 { blob, mimeType, durationMs, startedAt }
// 성공: { transcript, replyText, replyAudioUrl, timings: { sttMs, llmMs, ttsMs, totalMs }, roundTripMs }
// 실패: TurnError(code, message, retryable). retryable이면 같은 turnId · 같은 녹음으로 다시 보낸다.
export async function sendTurn(turnId, recording) {
  const { blob, mimeType, durationMs, startedAt } = recording;
  const form = new FormData();
  form.append("meta", JSON.stringify({ turnId, mimeType, durationMs, recordedAt: startedAt }));
  form.append("audio", blob, `turn.${extension(mimeType)}`);

  const t0 = performance.now();
  let res;
  let body;
  try {
    res = await fetch(`${server}/poc/turns`, { method: "POST", body: form, signal: AbortSignal.timeout(CLIENT_TIMEOUT_MS) });
    body = await res.json();
  } catch (err) {
    if (err.name === "TimeoutError" || err.name === "AbortError") {
      throw new TurnError(ErrorCode.TIMEOUT, `no response in ${CLIENT_TIMEOUT_MS}ms`, true);
    }
    if (!res) throw new TurnError(ErrorCode.NETWORK_ERROR, err.message, true);
    throw new TurnError(ErrorCode.INTERNAL_ERROR, `HTTP ${res.status}, response is not JSON`, res.status >= 500);
  }
  if (!res.ok) {
    const error = body?.error ?? {};
    throw new TurnError(error.code ?? ErrorCode.INTERNAL_ERROR, error.message ?? `HTTP ${res.status}`, error.retryable ?? res.status >= 500);
  }
  return {
    transcript: body.transcript,
    replyText: body.reply.text,
    replyAudioUrl: new URL(body.reply.audioUrl, server).href, // 경로면 페이지가 아니라 서버 기준으로 푼다
    timings: body.timings,
    roundTripMs: Math.round(performance.now() - t0),
  };
}

function extension(mimeType) {
  return { "audio/webm": "webm", "audio/mp4": "m4a", "audio/wav": "wav" }[mimeType.split(";")[0]] ?? "bin";
}
