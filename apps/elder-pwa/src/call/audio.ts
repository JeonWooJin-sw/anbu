// 질문 음성 재생과 대답 녹음. poc/one-turn/client의 player.js · recorder.js를 옮겨 왔다.
// 규칙: 마이크는 통화를 시작할 때 한 번 열어 통화가 끝날 때까지 둔다. 녹음은 질문 재생이 끝난 뒤에만 한다.
// 질문마다 마이크를 새로 열면 여는 시간 동안 대답 앞부분이 잘린다.

// ── 재생 ────────────────────────────────────────────────────────────────
// 안드로이드 · iOS는 사용자 탭 없이 시작한 재생을 막을 수 있다.
// [받기]를 누를 때 Audio 요소 하나를 깨워 두고 통화 내내 재사용한다.
const audio = new Audio();
let unlocked = false;

/** [받기] 탭 핸들러 안에서, 첫 await 전에 부른다 */
export function unlockAudio(): void {
  if (unlocked) return;
  unlocked = true;
  audio.src = silentWav();
  audio.play().then(
    () => audio.pause(),
    () => {
      unlocked = false;
    },
  );
}

/** 재생 중인 음성을 끝난 것으로 처리하는 함수 (닫기에서 부른다) */
let finishPlayback: (() => void) | null = null;

/** 서버가 준 Base64 mp3를 끝까지 재생한다. 재생할 수 없으면 실패로 끝난다 */
export function playBase64(base64: string): Promise<void> {
  const url = URL.createObjectURL(new Blob([decodeBase64(base64)], { type: 'audio/mpeg' }));
  return new Promise<void>((resolve, reject) => {
    finishPlayback = resolve;
    audio.onended = () => resolve();
    audio.onerror = () => reject(new Error('질문 음성을 재생하지 못했어요'));
    audio.src = url;
    audio.play().catch(reject);
  }).finally(() => {
    finishPlayback = null;
    URL.revokeObjectURL(url);
  });
}

/** 재생을 바로 멈춘다. 기다리던 playBase64는 끝난 것으로 풀린다 */
export function stopPlayback(): void {
  audio.pause();
  finishPlayback?.();
}

function decodeBase64(base64: string): Uint8Array<ArrayBuffer> {
  const bin = atob(base64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes;
}

// 깨우기용 0.1초 무음 WAV를 코드로 만든다 (레포에 음성 파일을 두지 않는다)
function silentWav(rate = 8000, samples = 800): string {
  const view = new DataView(new ArrayBuffer(44 + samples));
  const text = (offset: number, s: string) =>
    [...s].forEach((c, i) => view.setUint8(offset + i, c.charCodeAt(0)));
  text(0, 'RIFF');
  view.setUint32(4, 36 + samples, true);
  text(8, 'WAVEfmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true); // PCM
  view.setUint16(22, 1, true); // mono
  view.setUint32(24, rate, true);
  view.setUint32(28, rate, true);
  view.setUint16(32, 1, true);
  view.setUint16(34, 8, true);
  text(36, 'data');
  view.setUint32(40, samples, true);
  for (let i = 0; i < samples; i++) view.setUint8(44 + i, 128); // 8bit PCM 무음
  return URL.createObjectURL(new Blob([view], { type: 'audio/wav' }));
}

// ── 녹음 ────────────────────────────────────────────────────────────────
// 계약은 audio/webm (03 §5). 크롬 · 안드로이드는 webm/opus를 쓴다.
const RECORD_TYPE = 'audio/webm;codecs=opus';

/** 마이크 입력 크기를 재는 간격 (말 끝 감지 · 음성 물결) */
const LEVEL_INTERVAL_MS = 100;

let stream: MediaStream | null = null;
let recorder: MediaRecorder | null = null;
let chunks: Blob[] = [];
let meterContext: AudioContext | null = null;
let meterTimer: number | null = null;
let meterSource: MediaStreamAudioSourceNode | null = null;

/**
 * 통화를 시작할 때 마이크를 연다. 통화가 끝나면 cancelRecording으로 끈다.
 * 권한이 없으면 DOMException(NotAllowedError), 지원하지 않으면 NotSupportedError를 던진다.
 */
export async function openMic(): Promise<void> {
  const supported =
    typeof MediaRecorder !== 'undefined' &&
    MediaRecorder.isTypeSupported(RECORD_TYPE) &&
    Boolean(navigator.mediaDevices?.getUserMedia);
  if (!supported) {
    throw new DOMException('이 브라우저는 녹음을 지원하지 않아요 (HTTPS 또는 localhost 필요)', 'NotSupportedError');
  }
  stream = await navigator.mediaDevices.getUserMedia({ audio: true });
}

/** 열어 둔 마이크로 녹음을 시작한다. onLevel이 있으면 녹음하는 동안 0.1초마다 입력 크기(0~1)를 알려 준다 */
export function startRecording(onLevel?: (level: number) => void): void {
  if (!stream) throw new Error('마이크가 열려 있지 않아요');
  recorder = new MediaRecorder(stream, { mimeType: RECORD_TYPE });
  chunks = [];
  recorder.ondataavailable = (e) => {
    if (e.data.size) chunks.push(e.data);
  };
  recorder.start();
  if (onLevel) startMeter(stream, onLevel);
}

/**
 * 입력 크기 = 소리 파형의 RMS(0~1). 녹음 파일과는 상관없이 같은 마이크 입력을 따로 읽는다.
 * 측정에 실패해도 녹음은 그대로 둔다(말 끝 감지만 빠지고 "다 말했어요"로 넘어갈 수 있다).
 */
function startMeter(source: MediaStream, onLevel: (level: number) => void): void {
  try {
    meterContext ??= new AudioContext();
    void meterContext.resume();
    const analyser = meterContext.createAnalyser();
    analyser.fftSize = 1024;
    meterSource = meterContext.createMediaStreamSource(source);
    meterSource.connect(analyser);
    const samples = new Uint8Array(analyser.fftSize);
    meterTimer = window.setInterval(() => {
      analyser.getByteTimeDomainData(samples);
      let sum = 0;
      for (const s of samples) {
        const v = (s - 128) / 128;
        sum += v * v;
      }
      onLevel(Math.sqrt(sum / samples.length));
    }, LEVEL_INTERVAL_MS);
  } catch (e) {
    console.warn('마이크 입력 크기를 재지 못했어요', e);
  }
}

function stopMeter(): void {
  if (meterTimer !== null) window.clearInterval(meterTimer);
  meterTimer = null;
  meterSource?.disconnect();
  meterSource = null;
}

/** 녹음을 끝낸다 → 녹음 파일. 마이크는 다음 질문을 위해 열어 둔다 */
export function stopRecording(): Promise<Blob> {
  const rec = recorder;
  if (!rec) return Promise.reject(new Error('녹음 중이 아니에요'));
  return new Promise((resolve) => {
    rec.onstop = () => {
      const blob = new Blob(chunks, { type: 'audio/webm' });
      stopMeter();
      recorder = null;
      resolve(blob);
    };
    rec.stop();
  });
}

/** 통화가 끝날 때(다 마침 · 닫기 · 오류) 녹음 중이면 버리고 마이크를 끈다 */
export function cancelRecording(): void {
  if (recorder && recorder.state !== 'inactive') {
    recorder.onstop = null;
    recorder.stop();
  }
  releaseMic();
}

function releaseMic(): void {
  stopMeter();
  stream?.getTracks().forEach((track) => track.stop());
  stream = null;
  recorder = null;
}
