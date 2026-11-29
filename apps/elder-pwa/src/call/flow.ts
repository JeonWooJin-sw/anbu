// 통화 한 번의 진행 (03 §5.2 · §5.3 · §9.2 · §9.6).
// 통화 시작 → [질문 재생 → 녹음 → 대답 제출 → next에 따라 반복] → 종료.
// 화면은 onPhase · onLevel로 지금 단계와 마이크 입력 크기를 받아 그리기만 한다.
import { elderApi, type AnswerInput, type AnswerResult, type Question } from '../api/client';
import { NextAction } from '../api/generated/enums';
import { ApiError, ErrorCode } from '../api/http';
import { cancelRecording, openMic, playBase64, startRecording, stopPlayback, stopRecording } from './audio';
import { createEndpointDetector, MAX_RECORD_MS } from './endpoint';

/** 진행 점 표시용: 지금 몇 번째 질문인지 / 전체 질문 수 */
export interface Progress {
  no: number;
  total: number;
}

export type Phase =
  | { kind: 'preparing'; progress: Progress | null } // E-07a 잠시만요 (녹음 안 함)
  | { kind: 'playing'; text: string; progress: Progress } // E-07b 들어 보세요 (녹음 안 함)
  | { kind: 'listening'; text: string; retry: boolean; progress: Progress } // E-07c 말씀하세요 · E-07e 한 번 더
  | { kind: 'checking'; text: string; progress: Progress }; // E-07d 확인하고 있어요

/** 통화가 어떻게 끝났는지: 다 답함 · 닫기로 그만둠(부분 완료) · 위험 발언으로 끝남 */
export type CallOutcome = 'completed' | 'closed' | 'danger';

export interface CallHooks {
  onPhase(phase: Phase): void;
  /** 듣는 중 마이크 입력 크기(0~1). 음성 물결에 쓴다 (03 §9.2 ⑦) */
  onLevel(level: number): void;
  /** "다 말했어요"를 누르면 끝나는 Promise */
  waitForDone(): Promise<void>;
  /** 닫기를 누르면 abort된다 (03 §9.2 ②) */
  signal: AbortSignal;
}

type Notice = NonNullable<AnswerResult['notice']>;

/** 대답 제출이 실패하면 이만큼 기다렸다가 같은 녹음을 다시 보낸다. 횟수 = 길이, 명세상 한 번만 (03 §5.3 · §9.6) */
const RESEND_DELAYS_MS = [1000];

export async function runCall(sessionId: string, hooks: CallHooks): Promise<CallOutcome> {
  const { signal } = hooks;
  signal.addEventListener('abort', stopPlayback, { once: true }); // 닫으면 재생도 바로 멈춘다

  hooks.onPhase({ kind: 'preparing', progress: null });
  const first = await elderApi.start(sessionId);
  const total = first.totalQuestions;

  let question: Question | null = first.question;
  let notice: Notice | null = null;
  let attempt: 1 | 2 = 1;
  let outcome: CallOutcome = 'completed';

  try {
    // 마이크는 통화 동안 열어 둔다. 질문마다 새로 열면 그 시간 동안 대답 앞부분이 잘린다
    await openMic();
    while (question && !signal.aborted) {
      const progress = { no: question.no, total };
      // 1) 안내(재질문이면 "한 번 더 말씀해 주세요.") → 질문 음성. 이 동안 녹음하지 않는다
      hooks.onPhase({ kind: 'playing', text: question.text, progress });
      if (notice) await playOrSkip(notice.audio, signal);
      await playOrSkip(question.audio, signal);
      if (signal.aborted) break;

      // 2) 재생이 끝난 뒤에만 녹음한다. 말 끝 · "다 말했어요" · 60초 · 닫기 중 먼저 오는 것까지 듣는다
      const listening = listenForAnswer(hooks);
      startRecording(listening.onLevel);
      hooks.onPhase({ kind: 'listening', text: question.text, retry: attempt === 2, progress });
      const noSpeech = await listening.ended;
      if (signal.aborted) break;
      const audio = await stopRecording();

      // 3) 대답 제출 → 다음 동작
      hooks.onPhase({ kind: 'checking', text: question.text, progress });
      const res = await submitWithResend(sessionId, { questionNo: question.no, attempt, audio, noSpeech }, signal);
      notice = res.notice;

      if (res.next === NextAction.END) {
        // 위험 발언으로 끝날 때만 고정 안내가 온다(03 §5.2). 들려주고 끝낸다. 서버가 이미 세션을 닫았다
        if (notice) {
          outcome = 'danger';
          hooks.onPhase({ kind: 'playing', text: notice.text, progress });
          await playOrSkip(notice.audio, signal);
        }
        question = null;
      } else {
        attempt = res.next === NextAction.RETRY ? 2 : 1; // RETRY면 같은 질문이 다시 온다
        question = res.question;
      }
    }
  } catch (e) {
    if (!signal.aborted) throw e; // 닫기 때문에 끊긴 요청은 오류가 아니다
  } finally {
    cancelRecording(); // 도중에 실패하거나 닫아도 마이크는 반드시 끈다
  }

  if (signal.aborted) {
    await endSession(sessionId, true); // 답한 데까지 저장되고 부분 완료로 남는다
    return 'closed';
  }
  if (outcome !== 'danger') await endSession(sessionId, false);
  return outcome;
}

/**
 * 대답이 끝나는 때를 기다린다 (03 §9.2).
 * 마이크 입력 크기로 말 끝을 보고(endpoint.ts), "다 말했어요" · 60초 · 닫기도 함께 기다린다. 먼저 오는 것으로 끝난다.
 * ended는 말소리를 한 번도 듣지 못하고 끝났으면(말 끝 감지의 no-speech) true다. 서버에 noSpeech로 알린다(#121).
 */
function listenForAnswer(hooks: CallHooks): { onLevel: (level: number) => void; ended: Promise<boolean> } {
  const detector = createEndpointDetector(Date.now());
  let resolveEnded: (noSpeech: boolean) => void = () => {};
  const ended = new Promise<boolean>((resolve) => {
    resolveEnded = resolve;
  });
  const finish = () => resolveEnded(false);

  const maxTimer = window.setTimeout(finish, MAX_RECORD_MS);
  hooks.signal.addEventListener('abort', finish, { once: true });
  void hooks.waitForDone().then(finish);
  void ended.then(() => {
    window.clearTimeout(maxTimer);
    hooks.signal.removeEventListener('abort', finish);
  });

  return {
    onLevel(level) {
      hooks.onLevel(level);
      const reason = detector.push(level, Date.now());
      if (reason) resolveEnded(reason === 'no-speech');
    },
    ended,
  };
}

/**
 * 서버 오류 · 시간 초과 · 네트워크 오류면 같은 녹음 · 같은 questionNo · attempt로 다시 보낸다 (03 §9.6).
 * 서버는 이미 처리한 (질문 번호, 시도 번호)면 저장된 응답을 그대로 돌려준다(§5.1). 그래도 안 되면 던진다.
 */
async function submitWithResend(sessionId: string, input: AnswerInput, signal: AbortSignal): Promise<AnswerResult> {
  for (let i = 0; ; i++) {
    try {
      return await elderApi.submitAnswer(sessionId, input, signal);
    } catch (e) {
      const delay = RESEND_DELAYS_MS[i];
      if (delay === undefined || !isRetryable(e)) throw e;
      await sleep(delay, signal);
    }
  }
}

const isRetryable = (e: unknown) =>
  e instanceof ApiError && (e.code === ErrorCode.TRY_AGAIN || e.code === ErrorCode.NETWORK || e.status >= 500);

/** 위험 발언으로 서버가 이미 닫은 세션이면 409가 온다. 그래도 완료로 본다 (03 §5.3) */
async function endSession(sessionId: string, closedByUser: boolean): Promise<void> {
  try {
    await elderApi.end(sessionId, closedByUser);
  } catch (e) {
    if (!(e instanceof ApiError && e.code === ErrorCode.SESSION_ENDED)) throw e;
  }
}

/**
 * 음성을 재생한다. 재생할 수 없으면 자막을 읽을 시간(2초)만 주고 넘어간다.
 * 소리가 안 나와도 통화가 멈추지 않게 하기 위해서다. (목 서버 · Fake는 진짜 음성을 주지 않는다)
 */
async function playOrSkip(base64: string, signal: AbortSignal): Promise<void> {
  if (signal.aborted) return;
  try {
    await playBase64(base64);
  } catch {
    await sleep(2000, signal).catch(() => {});
  }
}

/** 기다린다. 닫으면 바로 AbortError로 끝난다 */
function sleep(ms: number, signal: AbortSignal): Promise<void> {
  return new Promise((resolve, reject) => {
    if (signal.aborted) return reject(new DOMException('닫힘', 'AbortError'));
    const id = window.setTimeout(resolve, ms);
    signal.addEventListener(
      'abort',
      () => {
        window.clearTimeout(id);
        reject(new DOMException('닫힘', 'AbortError'));
      },
      { once: true },
    );
  });
}
