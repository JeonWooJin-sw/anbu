// 통화 한 번의 진행 (03 §5.2 · §5.3).
// 통화 시작 → [질문 재생 → 녹음 → 대답 제출 → next에 따라 반복] → 종료.
// 화면은 onPhase로 지금 단계를 받아 그리기만 한다.
import { elderApi, type AnswerInput, type AnswerResult, type Question } from '../api/client';
import { NextAction } from '../api/generated/enums';
import { ApiError, ErrorCode } from '../api/http';
import { cancelRecording, playBase64, startRecording, stopRecording } from './audio';

/** 진행 점 표시용: 지금 몇 번째 질문인지 / 전체 질문 수 */
export interface Progress {
  no: number;
  total: number;
}

export type Phase =
  | { kind: 'preparing'; progress: Progress | null } // E-07a 잠시만요 (마이크 꺼짐)
  | { kind: 'playing'; text: string; progress: Progress } // E-07b 들어 보세요 (마이크 꺼짐)
  | { kind: 'listening'; text: string; retry: boolean; progress: Progress } // E-07c 말씀하세요 · E-07e 한 번 더
  | { kind: 'checking'; text: string; progress: Progress }; // E-07d 확인하고 있어요

export interface CallHooks {
  onPhase(phase: Phase): void;
  /** "다 말했어요"를 누르면 끝나는 Promise */
  waitForDone(): Promise<void>;
}

type Notice = NonNullable<AnswerResult['notice']>;

export async function runCall(sessionId: string, hooks: CallHooks): Promise<void> {
  hooks.onPhase({ kind: 'preparing', progress: null });
  const first = await elderApi.start(sessionId);
  const total = first.totalQuestions;

  let question: Question | null = first.question;
  let notice: Notice | null = null;
  let attempt: 1 | 2 = 1;

  try {
    while (question) {
      const progress = { no: question.no, total };
      // 1) 안내(재질문이면 "한 번 더 말씀해 주세요.") → 질문 음성. 이 동안 마이크는 꺼져 있다
      hooks.onPhase({ kind: 'playing', text: question.text, progress });
      if (notice) await playOrSkip(notice.audio);
      await playOrSkip(question.audio);

      // 2) 재생이 끝난 뒤에만 마이크를 켠다
      await startRecording();
      hooks.onPhase({ kind: 'listening', text: question.text, retry: attempt === 2, progress });
      await hooks.waitForDone();
      const audio = await stopRecording();

      // 3) 대답 제출 → 다음 동작
      hooks.onPhase({ kind: 'checking', text: question.text, progress });
      const res = await submitWithRetry(sessionId, { questionNo: question.no, attempt, audio });
      notice = res.notice;

      if (res.next === NextAction.END) {
        // 위험 발언으로 끝날 때는 고정 안내가 온다. 들려주고 끝낸다
        if (notice) {
          hooks.onPhase({ kind: 'playing', text: notice.text, progress });
          await playOrSkip(notice.audio);
        }
        question = null;
      } else {
        attempt = res.next === NextAction.RETRY ? 2 : 1; // RETRY면 같은 질문이 다시 온다
        question = res.question;
      }
    }
  } finally {
    cancelRecording(); // 도중에 실패해도 마이크는 반드시 끈다
  }

  await endSession(sessionId);
}

/** 503 TRY_AGAIN이면 같은 녹음 · 같은 questionNo · attempt로 한 번만 다시 보낸다 (03 §5.3) */
async function submitWithRetry(sessionId: string, input: AnswerInput): Promise<AnswerResult> {
  try {
    return await elderApi.submitAnswer(sessionId, input);
  } catch (e) {
    if (e instanceof ApiError && e.code === ErrorCode.TRY_AGAIN) {
      return elderApi.submitAnswer(sessionId, input);
    }
    throw e;
  }
}

/** 위험 발언으로 서버가 이미 닫은 세션이면 409가 온다. 그래도 완료로 본다 (03 §5.3) */
async function endSession(sessionId: string): Promise<void> {
  try {
    await elderApi.end(sessionId, false);
  } catch (e) {
    if (!(e instanceof ApiError && e.code === ErrorCode.SESSION_ENDED)) throw e;
  }
}

/**
 * 음성을 재생한다. 재생할 수 없으면 자막을 읽을 시간(2초)만 주고 넘어간다.
 * 소리가 안 나와도 통화가 멈추지 않게 하기 위해서다. (목 서버는 진짜 음성을 주지 않는다)
 */
async function playOrSkip(base64: string): Promise<void> {
  try {
    await playBase64(base64);
  } catch {
    await new Promise((r) => setTimeout(r, 2000));
  }
}
