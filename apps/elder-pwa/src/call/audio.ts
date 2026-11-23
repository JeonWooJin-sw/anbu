// 질문 음성 재생과 대답 녹음. poc/one-turn/client의 player.js · recorder.js를 옮겨 왔다.
// 규칙: 마이크는 녹음하는 동안에만 켠다. 재생 중 · 준비 중에는 꺼져 있다 (AGENTS.md).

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

/** 서버가 준 Base64 mp3를 끝까지 재생한다. 재생할 수 없으면 실패로 끝난다 */
export function playBase64(base64: string): Promise<void> {
  const url = URL.createObjectURL(new Blob([decodeBase64(base64)], { type: 'audio/mpeg' }));
  return new Promise<void>((resolve, reject) => {
    audio.onended = () => resolve();
    audio.onerror = () => reject(new Error('질문 음성을 재생하지 못했어요'));
    audio.src = url;
    audio.play().catch(reject);
  }).finally(() => URL.revokeObjectURL(url));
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

let stream: MediaStream | null = null;
let recorder: MediaRecorder | null = null;
let chunks: Blob[] = [];

/**
 * 마이크를 켜고 녹음을 시작한다.
 * 권한이 없으면 DOMException(NotAllowedError), 지원하지 않으면 NotSupportedError를 던진다.
 */
export async function startRecording(): Promise<void> {
  const supported =
    typeof MediaRecorder !== 'undefined' &&
    MediaRecorder.isTypeSupported(RECORD_TYPE) &&
    Boolean(navigator.mediaDevices?.getUserMedia);
  if (!supported) {
    throw new DOMException('이 브라우저는 녹음을 지원하지 않아요 (HTTPS 또는 localhost 필요)', 'NotSupportedError');
  }
  stream = await navigator.mediaDevices.getUserMedia({ audio: true });
  try {
    recorder = new MediaRecorder(stream, { mimeType: RECORD_TYPE });
  } catch (e) {
    releaseMic();
    throw e;
  }
  chunks = [];
  recorder.ondataavailable = (e) => {
    if (e.data.size) chunks.push(e.data);
  };
  recorder.start();
}

/** 녹음을 끝내고 마이크를 끈다 → 녹음 파일 */
export function stopRecording(): Promise<Blob> {
  const rec = recorder;
  if (!rec) return Promise.reject(new Error('녹음 중이 아니에요'));
  return new Promise((resolve) => {
    rec.onstop = () => {
      const blob = new Blob(chunks, { type: 'audio/webm' });
      releaseMic();
      resolve(blob);
    };
    rec.stop();
  });
}

/** 오류 · 화면 이탈 때 녹음을 버리고 마이크를 끈다 */
export function cancelRecording(): void {
  if (recorder && recorder.state !== 'inactive') {
    recorder.onstop = null;
    recorder.stop();
  }
  releaseMic();
}

function releaseMic(): void {
  stream?.getTracks().forEach((track) => track.stop());
  stream = null;
  recorder = null;
}
