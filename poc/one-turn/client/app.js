// 화면과 한 턴 흐름: 대기 → 녹음 중 → 전송 중 → 재생 중 → 대기 (실패하면 오류).
// 서버 호출은 api.js, 녹음은 recorder.js, 재생은 player.js가 맡는다.
// 값마다 출처 배지(브라우저 측정 · 서버 측정 · 서버 실제 · 목 · 미표시)를 붙여 실제 값과 목 값을 구분한다.
import { ErrorCode, LIMITS, Mode, Source, sendTurn, server } from "./api.js";
import * as recorder from "./recorder.js";
import * as player from "./player.js";

const STAGES = ["stt", "llm", "tts"];
const STAGE_NAME = { stt: "STT", llm: "LLM", tts: "TTS" };
const STATE_LABEL = { idle: "대기", recording: "녹음 중", sending: "전송 중", playing: "재생 중", error: "오류" };
const LONG_NOTICE_MS = 20_000; // v4 4.5: 20초가 지나면 표시만 한다
const BADGE = {
  browser: "브라우저 측정",
  server: "서버 측정",
  [Source.REAL]: "서버 실제",
  [Source.MOCK]: "목 (가짜)",
  [Source.UNKNOWN]: "미표시",
};
const MODE_TEXT = {
  [Mode.MOCK]: () => "목 모드 — 응답은 고정 문장이에요",
  [Mode.PARTIAL]: (stages) => `일부 실제 연결 — ${STAGES.map((s) => `${STAGE_NAME[s]} ${BADGE[stages[s].source]}`).join(" · ")}`,
  [Mode.REAL]: () => "실제 연결 — STT · LLM · TTS 모두 서버 실제",
  [Mode.UNKNOWN]: () => "연결 방식 미표시 — 서버가 providers를 채우지 않았어요",
};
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
const params = new URLSearchParams(location.search);
const reducedMotion = matchMedia("(prefers-reduced-motion: reduce)");
let state = "idle";
let pending = null; // 마지막으로 보낸 턴 { turnId, recording }. 다시 보내기는 같은 turnId로 보낸다
let lastRecording = null; // { recording, url }. 내 녹음 다시 듣기용이고 서버로 보내지 않는다
let autoStop = null;
let ticker = null;
let meterFrame = 0;
let progressFrame = 0;
const levels = [];

// 테스트용 옵션: ?theme=light|dark, ?mime=webm|mp4
const theme = params.get("theme");
if (theme === "light" || theme === "dark") document.documentElement.dataset.theme = theme;
const mimeName = params.get("mime");
const forcedType = mimeName && Object.hasOwn(recorder.TYPES, mimeName) ? recorder.TYPES[mimeName] : null;
if (mimeName && !forcedType) showNotice("?mime=에는 webm 또는 mp4만 쓸 수 있어요. 기본 형식으로 녹음해요.", true);
else if (forcedType && !recorder.isSupported(forcedType)) showNotice(`이 브라우저는 ${forcedType} 녹음을 지원하지 않아요 (?mime=${mimeName})`, true);
else if (forcedType) showNotice(`녹음 형식 고정: ${forcedType} (?mime=${mimeName})`);

$("server").textContent = server;
$("timer-max").textContent = `/ ${clock(LIMITS.maxMs, false)}`;
$("record").addEventListener("click", onRecordClick);
$("retry").addEventListener("click", () => {
  player.unlock();
  if (state === "error" && pending) send(pending);
});
$("rerecord").addEventListener("click", () => {
  hideError();
  setState("idle");
  onRecordClick();
});
$("replay").addEventListener("click", () => {
  player.unlock();
  if ((state === "idle" || state === "error") && lastRecording) {
    playAudio(lastRecording.url, lastRecording.recording.durationMs, state);
  }
});
addEventListener("resize", drawMeter);
setState("idle");
drawMeter();

async function onRecordClick() {
  player.unlock(); // iOS: 탭 안에서 Audio 요소를 먼저 활성화한다
  if (state === "recording") return finishRecording();
  if (state !== "idle" && state !== "error") return;
  hideError();
  $("record").disabled = true; // 권한 창이 떠 있는 동안 두 번 시작하지 않게
  try {
    await recorder.start(forcedType);
  } catch (err) {
    return showError(err.name, err.message);
  }
  setState("recording");
  renderTimer(0);
  startMeter();
  autoStop = setTimeout(finishRecording, LIMITS.maxMs);
  ticker = setInterval(() => renderTimer(recorder.elapsedMs()), 100);
}

async function finishRecording() {
  if (state !== "recording") return;
  clearTimeout(autoStop);
  clearInterval(ticker);
  setState("sending");
  const recording = await recorder.stop();
  stopMeter();
  renderTimer(recording.durationMs);
  setRecording(recording);
  if (recording.durationMs < LIMITS.minMs) return showError(ErrorCode.AUDIO_TOO_SHORT, "서버로 보내지 않았어요");
  await send({ turnId: crypto.randomUUID(), recording });
}

async function send(turn) {
  pending = turn;
  hideError();
  setState("sending");
  renderResult(null);
  let result;
  try {
    result = await sendTurn(turn.turnId, turn.recording);
  } catch (err) {
    return showError(err.code ?? ErrorCode.INTERNAL_ERROR, err.message, err.retryable);
  }
  pending = null;
  renderResult(result);
  const played = await playAudio(result.replyAudioUrl, 0);
  if (played) {
    $("t-audio").textContent = ms(played.startMs);
    $("reply-audio").textContent = played.durationSec ? `${played.durationSec.toFixed(1)}초 재생함` : "재생함";
  }
}

// 재생하는 동안 마이크는 꺼져 있다. 끝나면 after 상태로 돌아간다.
async function playAudio(url, fallbackMs, after = "idle") {
  setState("playing");
  $("progress").hidden = false;
  const tick = () => {
    const { current, duration } = player.progress();
    const total = duration || fallbackMs / 1000;
    $("progress-fill").style.width = `${total ? Math.min(100, (current / total) * 100) : 0}%`;
    $("progress-time").textContent = `${current.toFixed(1)} / ${total.toFixed(1)}초`;
    progressFrame = requestAnimationFrame(tick);
  };
  tick();
  try {
    const { startMs } = await player.play(url);
    setState(after);
    return { startMs, durationSec: player.progress().duration };
  } catch (err) {
    showError("PLAYBACK_FAILED", err.message);
    return null;
  } finally {
    cancelAnimationFrame(progressFrame);
    $("progress").hidden = true;
  }
}

function setState(next) {
  state = next;
  document.body.dataset.state = next;
  $("state").textContent = STATE_LABEL[next];
  const busy = next === "sending" || next === "playing";
  $("record").disabled = busy;
  $("record").setAttribute("aria-label", next === "recording" ? "녹음 정지" : "녹음 시작");
  $("replay").disabled = busy || next === "recording";
  $("retry").disabled = $("rerecord").disabled = next !== "error";
}

function showError(code, detail = "", retryable = false) {
  $("error-title").textContent = GUIDE[code] ?? GUIDE[ErrorCode.INTERNAL_ERROR];
  $("error-detail").textContent = [code, detail].filter(Boolean).join(" · ");
  $("retry").hidden = !retryable;
  $("error").hidden = false;
  setState("error");
}

function hideError() {
  $("error").hidden = true;
}

function showNotice(text, warn = false) {
  $("notice").textContent = text;
  $("notice").dataset.warn = warn;
  $("notice").hidden = false;
}

function setRecording(recording) {
  if (lastRecording) URL.revokeObjectURL(lastRecording.url);
  lastRecording = { recording, url: URL.createObjectURL(recording.blob) };
  $("sent-type").textContent = recording.mimeType;
  $("sent-size").textContent = `${(recording.blob.size / 1024).toFixed(1)}KB (${recording.blob.size.toLocaleString("ko-KR")}B)`;
  $("sent-length").textContent = `${(recording.durationMs / 1000).toFixed(1)}초`;
  $("replay").hidden = false;
}

function renderResult(result) {
  const t = result?.timings ?? {};
  const total = STAGES.reduce((sum, stage) => sum + (t[`${stage}Ms`] ?? 0), 0);
  $("transcript").textContent = result?.transcript ?? "-";
  $("reply").textContent = result?.replyText ?? "-";
  $("reply-audio").textContent = result ? "재생 중…" : "-";
  for (const stage of STAGES) {
    const info = result?.stages[stage];
    setBadge($(`b-${stage}`), info?.source);
    setBadge($(`bt-${stage}`), info?.source);
    $(`p-${stage}`).textContent = info?.source === Source.REAL ? info.provider : "";
    const value = t[`${stage}Ms`];
    $(`t-${stage}`).textContent = result && stage === "stt" && value == null ? "LLM에 포함" : ms(value);
    $(`stack-${stage}`).style.flexGrow = total ? value ?? 0 : 0;
  }
  $("t-total").textContent = ms(t.totalMs);
  $("t-round").textContent = ms(result?.roundTripMs);
  $("t-audio").textContent = "-";
  if (result) {
    $("mode").dataset.mode = result.mode;
    $("mode").textContent = MODE_TEXT[result.mode](result.stages);
  }
  renderArrival(result);
}

// 보낸 녹음과 서버가 받은 녹음(received)을 비교해 입력이 제대로 도착했는지 보여 준다.
function renderArrival(result) {
  const arrival = result?.arrival;
  setBadge($("b-arrival"), arrival ? "server" : null);
  $("arrival").dataset.ok = arrival ? arrival.ok : "";
  $("arrival-detail").textContent = "";
  if (!result) return ($("arrival").textContent = "-");
  if (!arrival) return ($("arrival").textContent = "서버가 받은 녹음 정보를 주지 않았어요");
  const { received } = arrival;
  const problems = [
    !arrival.sameBytes && "크기가 달라요",
    !arrival.sameType && "형식이 달라요",
    !arrival.sameDuration && `길이가 ${arrival.durationGapMs}ms 달라요`,
  ].filter(Boolean);
  $("arrival").textContent = arrival.ok ? "서버가 같은 녹음을 받았어요 ✓" : `⚠︎ 서버가 받은 녹음이 달라요 — ${problems.join(" · ")}`;
  const length = received.durationMs == null ? "길이는 재지 않음" : `서버가 잰 길이 ${(received.durationMs / 1000).toFixed(1)}초`;
  $("arrival-detail").textContent = `받은 값: ${received.bytes.toLocaleString("ko-KR")}B · ${received.mimeType} · ${length}`;
}

function setBadge(el, source) {
  el.dataset.source = source ?? "";
  el.textContent = BADGE[source] ?? "";
}

function renderTimer(elapsed) {
  $("timer").textContent = clock(elapsed, true);
  $("long").hidden = elapsed < LONG_NOTICE_MS;
}

// 녹음 중 입력 레벨을 그린다. 움직임 줄이기 설정이면 흐르는 막대 대신 레벨 막대 하나만 그린다.
function startMeter() {
  levels.length = 0;
  let last = 0;
  const step = (now) => {
    if (now - last >= 50) {
      levels.push(recorder.level());
      if (levels.length > 400) levels.shift();
      last = now;
    }
    drawMeter();
    meterFrame = requestAnimationFrame(step);
  };
  meterFrame = requestAnimationFrame(step);
}

function stopMeter() {
  cancelAnimationFrame(meterFrame);
  drawMeter();
}

function drawMeter() {
  const canvas = $("meter");
  const dpr = devicePixelRatio || 1;
  const w = canvas.clientWidth;
  const h = canvas.clientHeight;
  canvas.width = Math.round(w * dpr);
  canvas.height = Math.round(h * dpr);
  const ctx = canvas.getContext("2d");
  ctx.scale(dpr, dpr);
  ctx.fillStyle = getComputedStyle(canvas).color;
  const pill = (x, y, width, height) => {
    ctx.beginPath();
    ctx.roundRect ? ctx.roundRect(x, y, width, height, Math.min(width, height) / 2) : ctx.rect(x, y, width, height);
    ctx.fill();
  };
  if (reducedMotion.matches) {
    const level = state === "recording" ? levels.at(-1) ?? 0 : 0;
    ctx.globalAlpha = 0.25;
    pill(0, h / 2 - 3, w, 6);
    ctx.globalAlpha = 1;
    return pill(0, h / 2 - 3, Math.max(6, w * level), 6);
  }
  const bar = 3;
  const gap = 2;
  const count = Math.floor(w / (bar + gap));
  const shown = levels.slice(-count);
  for (let i = 0; i < count; i++) {
    const level = shown[i - (count - shown.length)] ?? 0;
    const height = Math.max(2, level * h);
    pill(i * (bar + gap), (h - height) / 2, bar, height);
  }
}

function clock(msValue, tenths) {
  const seconds = Math.floor(msValue / 1000);
  const base = `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
  return tenths ? `${base}.${Math.floor((msValue % 1000) / 100)}` : base;
}

function ms(value) {
  return value == null ? "-" : `${value.toLocaleString("ko-KR")}ms`;
}
