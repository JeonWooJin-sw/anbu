// 마이크 녹음. 서버 주소나 응답 모양은 모른다.
// 형식은 webm/opus(크롬 · 안드로이드) → mp4/AAC(사파리) 순으로 고르고, 변환하지 않고 그대로 넘긴다.
// 마이크는 녹음하는 동안에만 켠다. 정지하면 바로 끈다(반이중).

export const TYPES = Object.freeze({ webm: "audio/webm;codecs=opus", mp4: "audio/mp4" });
const PREFERRED_TYPES = [TYPES.webm, TYPES.mp4];

let stream = null;
let recorder = null;
let chosenType = null;
let chunks = [];
let startedAt = null;
let t0 = 0;
let audioContext = null; // 입력 레벨 측정용. 한 번 만들어 재사용한다
let source = null;
let analyser = null;
let samples = null;

export function isSupported(type) {
  return Boolean(window.MediaRecorder?.isTypeSupported(type));
}

// 사용자 탭 안에서 부른다. forcedType을 주면 그 형식만 쓴다(테스트용).
// 실패하면 DOMException(NotAllowedError · NotFoundError · NotSupportedError …)을 던진다.
export async function start(forcedType = null) {
  // iOS는 탭 밖에서 만든 AudioContext를 멈춰 둔다. 첫 await 전에 만들고 깨운다.
  audioContext ??= new AudioContext();
  audioContext.resume().catch(() => {});
  chosenType = forcedType ?? PREFERRED_TYPES.find(isSupported);
  if (!chosenType || !isSupported(chosenType) || !navigator.mediaDevices?.getUserMedia) {
    const what = forcedType ? `${forcedType} 녹음을` : "녹음을";
    throw new DOMException(`이 브라우저는 ${what} 지원하지 않아요 (HTTPS 또는 localhost 필요)`, "NotSupportedError");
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
  source = audioContext.createMediaStreamSource(stream);
  analyser = audioContext.createAnalyser();
  analyser.fftSize = 1024;
  samples = new Float32Array(analyser.fftSize);
  source.connect(analyser);
  recorder.start();
  startedAt = new Date().toISOString();
  t0 = performance.now();
}

export function elapsedMs() {
  return recorder ? performance.now() - t0 : 0;
}

// 지금 마이크 입력 크기(0~1, RMS 기준). 녹음 중이 아니면 0.
export function level() {
  if (!analyser) return 0;
  analyser.getFloatTimeDomainData(samples);
  let sum = 0;
  for (const v of samples) sum += v * v;
  return Math.min(1, Math.sqrt(sum / samples.length) * 5);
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
  source?.disconnect();
  stream?.getTracks().forEach((track) => track.stop());
  audioContext?.suspend().catch(() => {});
  stream = recorder = source = analyser = null;
}
