// 화면과 한 턴 흐름: 대기 → 녹음 중 → 전송 중 → 재생 중 → 대기.
// 서버 호출은 api.js, 녹음은 recorder.js, 재생은 player.js가 맡는다.
import { ErrorCode, LIMITS, sendTurn, server } from "./api.js";
import * as recorder from "./recorder.js";
import * as player from "./player.js";

const STATE_LABEL = { idle: "대기", recording: "녹음 중", sending: "전송 중", playing: "재생 중" };
const LONG_NOTICE_MS = 20_000; // v4 4.5: 20초가 지나면 표시만 한다
const GUIDE = {
  [ErrorCode.AUDIO_TOO_SHORT]: "조금 더 길게 말씀해 주세요.",
  [ErrorCode.AUDIO_TOO_LONG]: "조금 짧게 다시 말씀해 주세요.",
  [ErrorCode.AUDIO_UNSUPPORTED_FORMAT]: "이 기기의 녹음 형식을 서버가 받지 못했어요. (개발자 확인)",
  [ErrorCode.INVALID_REQUEST]: "요청 형식이 맞지 않아요. (개발자 확인)",
  [ErrorCode.TIMEOUT]: "응답이 늦어지고 있어요.",
  [ErrorCode.INTERNAL_ERROR]: "잠시 문제가 생겼어요.",
  [ErrorCode.NETWORK_ERROR]: "서버에 연결하지 못했어요. 서버 주소를 확인해 주세요.",
  NotAllowedError: "마이크 권한을 허용해 주세요.",
  NotFoundError: "마이크를 찾지 못했어요.",
  NotSupportedError: "이 브라우저에서는 녹음할 수 없어요.",
  PLAYBACK_FAILED: "응답 음성을 재생하지 못했어요.",
};

const $ = (id) => document.getElementById(id);
let state = "idle";
let pending = null; // 마지막으로 보낸 턴 { turnId, recording }. 다시 보내기는 같은 turnId로 보낸다
let autoStop = null;
let ticker = null;

$("server").textContent = server;
$("record").addEventListener("click", onRecordClick);
$("retry").addEventListener("click", () => {
  player.unlock();
  if (state === "idle" && pending) send(pending);
});
setState("idle");

async function onRecordClick() {
  player.unlock(); // iOS: 탭 안에서 Audio 요소를 먼저 활성화한다
  if (state === "recording") return finishRecording();
  if (state !== "idle") return;
  showGuide(null);
  $("record").disabled = true; // 권한 창이 떠 있는 동안 두 번 시작하지 않게
  try {
    await recorder.start();
  } catch (err) {
    $("record").disabled = false;
    return showGuide(err.name, err.message);
  }
  setState("recording");
  renderTimer(0);
  autoStop = setTimeout(finishRecording, LIMITS.maxMs);
  ticker = setInterval(() => renderTimer(recorder.elapsedMs()), 250);
}

async function finishRecording() {
  if (state !== "recording") return;
  clearTimeout(autoStop);
  clearInterval(ticker);
  setState("sending");
  const recording = await recorder.stop();
  renderTimer(recording.durationMs);
  $("sent").textContent = `${recording.mimeType} · ${(recording.blob.size / 1024).toFixed(1)}KB · ${recording.durationMs}ms`;
  if (recording.durationMs < LIMITS.minMs) {
    setState("idle");
    return showGuide(ErrorCode.AUDIO_TOO_SHORT, "보내지 않음");
  }
  await send({ turnId: crypto.randomUUID(), recording });
}

async function send(turn) {
  pending = turn;
  setState("sending");
  showGuide(null);
  renderResult(null);
  let result;
  try {
    result = await sendTurn(turn.turnId, turn.recording);
  } catch (err) {
    setState("idle");
    return showGuide(err.code ?? ErrorCode.INTERNAL_ERROR, err.message, err.retryable);
  }
  pending = null;
  renderResult(result);
  setState("playing");
  try {
    const { startMs } = await player.play(result.replyAudioUrl);
    $("t-audio").textContent = ms(startMs);
  } catch (err) {
    showGuide("PLAYBACK_FAILED", err.message);
  }
  setState("idle");
}

function setState(next) {
  state = next;
  document.body.dataset.state = next;
  $("state").textContent = STATE_LABEL[next];
  $("record").textContent = next === "recording" ? "녹음 정지" : "녹음 시작";
  $("record").disabled = next === "sending" || next === "playing";
  $("retry").disabled = next !== "idle";
}

function showGuide(code, detail = "", retryable = false) {
  $("guide").hidden = !code;
  $("guide-text").textContent = code ? GUIDE[code] ?? GUIDE[ErrorCode.INTERNAL_ERROR] : "";
  $("guide-code").textContent = code ? [code, detail].filter(Boolean).join(" · ") : "";
  $("retry").hidden = !retryable;
}

function renderTimer(elapsed) {
  const long = elapsed >= LONG_NOTICE_MS;
  $("timer").textContent = `${(elapsed / 1000).toFixed(1)}초 / ${LIMITS.maxMs / 1000}초${long ? " · 20초가 지났어요" : ""}`;
  $("timer").classList.toggle("long", long);
}

function renderResult(result) {
  const t = result?.timings ?? {};
  $("transcript").textContent = result?.transcript ?? "-";
  $("reply").textContent = result?.replyText ?? "-";
  $("t-stt").textContent = ms(t.sttMs);
  $("t-llm").textContent = ms(t.llmMs);
  $("t-tts").textContent = ms(t.ttsMs);
  $("t-total").textContent = ms(t.totalMs);
  $("t-round").textContent = ms(result?.roundTripMs);
  $("t-audio").textContent = "-";
}

function ms(value) {
  return value == null ? "-" : `${value}ms`;
}
