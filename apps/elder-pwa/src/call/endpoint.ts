// 말 끝 감지 (03 §9.2). 듣는 중 마이크 입력 크기를 보고 대답이 끝났는지 정한다.
// 값은 모두 "설정값, 실기기에서 조정"이다. 바꿀 때는 이 파일의 상수만 고친다.

/** 말을 한 뒤 이만큼 조용하면 대답이 끝난 것으로 보고 보낸다 (03 §9.2 "약 2초") */
export const END_SILENCE_MS = 2000;
/** 말을 아예 시작하지 않으면 이만큼 기다린 뒤 보낸다. 서버가 "한 번 더"로 다시 묻는다 (명세에 없는 값, #101 제안) */
export const NO_SPEECH_MS = 5000;
/** 녹음 최대 길이. 이때는 말 중이어도 멈추고 보낸다 (03 §9.2 "60초") */
export const MAX_RECORD_MS = 60_000;

/** 이보다 크면 말소리로 본다(RMS 0~1). 주변 소음이 크면 기준을 그만큼 올린다 */
const MIN_SPEECH_LEVEL = 0.02;
const NOISE_MARGIN = 3;
/**
 * 마이크가 켜진 직후 이만큼은 말소리로 보지 않고, 이때 가장 작은 소리를 주변 소음(바닥)으로 잡는다.
 * 켜질 때 딸깍 소리 · 질문 음성 끝자락을 말 시작으로 잘못 보지 않기 위해서다.
 * 가장 작은 값을 쓰므로 켜지자마자 말해도 말소리가 소음으로 잡히지 않는다(음절 사이는 조용하다).
 */
const WARMUP_MS = 400;
/** 말소리가 이만큼 이어져야 말을 시작한 것으로 본다. 짧은 잡음 한 번으로 보내지 않게 */
const MIN_SPEECH_MS = 300;
/** 음절 사이처럼 이보다 짧게 조용한 건 말이 이어지는 것으로 본다 */
const SPEECH_GAP_MS = 200;
/** 바닥 따라가기: 더 조용한 소리면 바로 내리고, 큰 소리에는 천천히(말소리면 더 천천히) 올린다 */
const RISE_ON_NOISE = 0.05;
const RISE_ON_SPEECH = 0.005;

export type EndReason = 'silence' | 'no-speech';

/** 녹음을 시작할 때 하나 만든다. push(크기, 시각)가 이유를 돌려주면 그때 보낸다 */
export function createEndpointDetector(startedAt: number) {
  let noiseFloor = Infinity; // 준비 시간 동안 가장 작은 소리로 정해진다
  let voiceSince: number | null = null; // 지금 이어지는 말소리가 시작된 시각
  let lastLoudAt = startedAt; // 마지막으로 기준보다 큰 소리가 난 시각
  let spoke = false; // 말을 시작했다고 본 적이 있는지
  let lastVoiceAt = startedAt;

  return {
    push(level: number, at: number): EndReason | null {
      if (at - startedAt < WARMUP_MS) {
        noiseFloor = Math.min(noiseFloor, level);
        return null;
      }
      if (!Number.isFinite(noiseFloor)) noiseFloor = level; // 준비 시간에 값이 하나도 없었으면

      const threshold = Math.max(MIN_SPEECH_LEVEL, noiseFloor * NOISE_MARGIN);
      const voice = level > threshold;
      if (level < noiseFloor) noiseFloor = level;
      else noiseFloor += (level - noiseFloor) * (voice ? RISE_ON_SPEECH : RISE_ON_NOISE);

      if (voice) {
        if (voiceSince === null || at - lastLoudAt > SPEECH_GAP_MS) voiceSince = at; // 새 말소리 시작
        lastLoudAt = at;
        if (at - voiceSince >= MIN_SPEECH_MS) spoke = true;
        if (spoke) lastVoiceAt = at;
      }

      if (!spoke) return at - startedAt >= NO_SPEECH_MS ? 'no-speech' : null;
      return at - lastVoiceAt >= END_SILENCE_MS ? 'silence' : null;
    },
  };
}
