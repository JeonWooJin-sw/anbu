// 마이크 녹음. 서버 주소나 응답 모양은 모른다.
// 형식은 webm/opus(크롬 · 안드로이드) → mp4/AAC(사파리) 순으로 고르고, 변환하지 않고 그대로 넘긴다.
// 마이크는 녹음하는 동안에만 켠다. 정지하면 바로 끈다(반이중).

const PREFERRED_TYPES = ["audio/webm;codecs=opus", "audio/mp4"];

let stream = null;
let recorder = null;
let chosenType = null;
let chunks = [];
let startedAt = null;
let t0 = 0;

// 사용자 탭 안에서 부른다. 실패하면 DOMException(NotAllowedError · NotFoundError · NotSupportedError …)을 던진다.
export async function start() {
  chosenType = window.MediaRecorder && PREFERRED_TYPES.find((t) => MediaRecorder.isTypeSupported(t));
  if (!chosenType || !navigator.mediaDevices?.getUserMedia) {
    throw new DOMException("이 브라우저에서는 녹음할 수 없어요 (HTTPS 또는 localhost 필요)", "NotSupportedError");
  }
  stream = await navigator.mediaDevices.getUserMedia({ audio: true });
  try {
    recorder = new MediaRecorder(stream, { mimeType: chosenType });
  } catch (err) {
    release();
    throw err;
  }
  chunks = [];
  recorder.ondataavailable = (e) => {
    if (e.data.size) chunks.push(e.data);
  };
  recorder.start();
  startedAt = new Date().toISOString();
  t0 = performance.now();
}

export function elapsedMs() {
  return recorder ? performance.now() - t0 : 0;
}

// 녹음을 끝내고 마이크를 끈다. 결과: { blob, mimeType, durationMs, startedAt }
export function stop() {
  const durationMs = Math.round(performance.now() - t0);
  return new Promise((resolve) => {
    recorder.onstop = () => {
      const mimeType = recorder.mimeType || chosenType;
      release();
      resolve({ blob: new Blob(chunks, { type: mimeType }), mimeType, durationMs, startedAt });
    };
    recorder.stop();
  });
}

function release() {
  stream?.getTracks().forEach((track) => track.stop());
  stream = null;
  recorder = null;
}
