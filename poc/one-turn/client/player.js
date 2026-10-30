// 응답 음성 재생. 서버 주소나 응답 모양은 모르고 URL만 받는다.
// iOS는 사용자 탭 없이 시작한 재생을 막는다. 첫 탭에서 Audio 요소 하나를 활성화해 두고 계속 재사용한다.

const audio = new Audio();
let unlocked = false;

// 사용자 탭 핸들러 안에서, 첫 await 전에 부른다.
export function unlock() {
  if (unlocked) return;
  unlocked = true;
  audio.src = silentWav();
  audio.play().then(
    () => audio.pause(),
    () => { unlocked = false; },
  );
}

// 끝까지 재생하면 { startMs }(play 호출부터 소리가 나기까지)로 끝난다.
export function play(url) {
  return new Promise((resolve, reject) => {
    const t0 = performance.now();
    let startMs = null;
    audio.onplaying = () => {
      startMs ??= Math.round(performance.now() - t0);
    };
    audio.onended = () => resolve({ startMs });
    audio.onerror = () => reject(new Error("응답 음성을 불러오지 못했어요"));
    audio.src = url;
    audio.play().catch(reject);
  });
}

// 재생 위치와 길이(초). 길이를 아직 모르면(webm 녹음 등) duration은 0이다.
export function progress() {
  return { current: audio.currentTime || 0, duration: Number.isFinite(audio.duration) ? audio.duration : 0 };
}

// 활성화용 0.1초 무음 WAV를 코드로 만든다(레포에 음성 파일을 두지 않는다). 8kHz 8bit mono.
function silentWav(rate = 8000, samples = 800) {
  const view = new DataView(new ArrayBuffer(44 + samples));
  const text = (offset, s) => [...s].forEach((c, i) => view.setUint8(offset + i, c.charCodeAt(0)));
  text(0, "RIFF");
  view.setUint32(4, 36 + samples, true);
  text(8, "WAVEfmt ");
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true); // PCM
  view.setUint16(22, 1, true); // mono
  view.setUint32(24, rate, true);
  view.setUint32(28, rate, true);
  view.setUint16(32, 1, true);
  view.setUint16(34, 8, true);
  text(36, "data");
  view.setUint32(40, samples, true);
  for (let i = 0; i < samples; i++) view.setUint8(44 + i, 128); // 8bit PCM의 무음은 128
  return URL.createObjectURL(new Blob([view], { type: "audio/wav" }));
}
