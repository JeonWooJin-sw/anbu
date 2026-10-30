// 한 턴 처리. 실제 STT · LLM · TTS를 붙일 때는 이 파일만 바꾼다(server.mjs는 그대로 둔다).
//
// 입력: processTurn({ audio, mimeType, meta, signal })
//   audio     Uint8Array — 받은 녹음 원본(webm/opus · mp4/aac · wav). 형식 · 길이 · 크기 검사는 server.mjs가 끝냈다
//   mimeType  받은 파일 파트의 Content-Type(없으면 meta.mimeType). 예: "audio/webm;codecs=opus"
//   meta      { turnId, mimeType, durationMs, recordedAt }
//   signal    AbortSignal — 서버 처리 기한(16초)이 지나면 abort된다. 외부 호출에 그대로 넘긴다
// 출력: { transcript, reply: { text, audio: { bytes, mimeType } }, timings: { sttMs, llmMs, ttsMs }, providers, received }
//   응답 음성은 audio/mpeg(권장) 또는 audio/wav. 외부 저장소를 쓰면 reply.audio 대신 reply.audioUrl을 돌려줘도 된다
//   timings.totalMs는 server.mjs가 잰다. STT+LLM 통합형이면 sttMs는 null로 두고 llmMs에 STT를 포함한다
//   providers { stt, llm, tts }: 실제 모델을 붙이면 반드시 "<업체>:<모델>"로 채운다. "mock"이면 화면에 목으로 보이고,
//     빠뜨린 단계는 server.mjs가 "unknown"으로 내보낸다(화면 "미표시")
//   received { bytes, mimeType, durationMs }: 실제로 받은 값. durationMs는 디코딩한 길이(재지 않으면 null)
// 실패: Error를 던진다. err.code에 명세 3.6의 코드(예: "TIMEOUT")를 넣으면 그 오류로, 없으면 INTERNAL_ERROR로 나간다.
//   err.stage("convert" · "stt" · "llm" · "tts")는 details.stage로, err.status = 503은 외부 AI 일시 장애로 나간다
// 받은 음성과 transcript를 로그나 파일로 남기지 않는다.
import { setTimeout as sleep } from "node:timers/promises";

// 단계마다 기다리는 시간. MOCK_STAGE_MS=6000으로 띄우면 16초 기한을 넘겨 TIMEOUT을 시험할 수 있다.
const STAGE_MS = Number(process.env.MOCK_STAGE_MS ?? 300);
const BEEP = beepWav();

export async function processTurn({ audio, mimeType, signal }) {
  const sttMs = await fakeStage(signal);
  const llmMs = await fakeStage(signal);
  const ttsMs = await fakeStage(signal);
  return {
    transcript: "어젯밤에는 잘 잤어요.",
    reply: {
      text: "잘 주무셨다니 다행이에요. 오늘 아침 식사는 하셨어요?",
      audio: { bytes: BEEP, mimeType: "audio/wav" },
    },
    timings: { sttMs, llmMs, ttsMs },
    providers: { stt: "mock", llm: "mock", tts: "mock" },
    received: { bytes: audio.length, mimeType, durationMs: wavDurationMs(audio) },
  };
}

async function fakeStage(signal) {
  const t0 = performance.now();
  await sleep(STAGE_MS, undefined, { signal });
  return Math.round(performance.now() - t0);
}

// WAV는 헤더로 길이를 잰다. webm · mp4는 디코더가 없어 재지 않는다(null).
function wavDurationMs(bytes) {
  const buf = Buffer.from(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  if (buf.length < 12 || buf.toString("ascii", 0, 4) !== "RIFF" || buf.toString("ascii", 8, 12) !== "WAVE") return null;
  let byteRate = 0;
  for (let offset = 12; offset + 8 <= buf.length; ) {
    const id = buf.toString("ascii", offset, offset + 4);
    const size = buf.readUInt32LE(offset + 4);
    if (id === "fmt " && offset + 20 <= buf.length) byteRate = buf.readUInt32LE(offset + 16);
    if (id === "data") return byteRate ? Math.round((Math.min(size, buf.length - offset - 8) / byteRate) * 1000) : null;
    offset += 8 + size + (size % 2);
  }
  return null;
}

// 레포에 음성 파일을 두지 않으려고 신호음(띵동, 0.6초)을 코드로 만든다. 16kHz mono PCM16 WAV.
function beepWav(rate = 16000) {
  const samples = [];
  for (const [freq, sec] of [[660, 0.25], [0, 0.1], [880, 0.25]]) {
    const n = Math.round(rate * sec);
    const fade = rate * 0.01;
    for (let i = 0; i < n; i++) {
      const envelope = Math.min(1, i / fade, (n - i) / fade);
      samples.push(freq ? Math.sin((2 * Math.PI * freq * i) / rate) * envelope * 0.3 : 0);
    }
  }
  const wav = Buffer.alloc(44 + samples.length * 2);
  wav.write("RIFF", 0);
  wav.writeUInt32LE(36 + samples.length * 2, 4);
  wav.write("WAVEfmt ", 8);
  wav.writeUInt32LE(16, 16);
  wav.writeUInt16LE(1, 20); // PCM
  wav.writeUInt16LE(1, 22); // mono
  wav.writeUInt32LE(rate, 24);
  wav.writeUInt32LE(rate * 2, 28);
  wav.writeUInt16LE(2, 32);
  wav.writeUInt16LE(16, 34);
  wav.write("data", 36);
  wav.writeUInt32LE(samples.length * 2, 40);
  samples.forEach((s, i) => wav.writeInt16LE(Math.round(s * 32767), 44 + i * 2));
  return wav;
}
