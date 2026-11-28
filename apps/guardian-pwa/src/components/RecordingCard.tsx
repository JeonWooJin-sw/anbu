// G-10 ④ 질문·대답 음성 듣기 (03 §9.5 ④) — 질문마다 질문 음성(questionAudioUrl) → 대답 녹음(audioUrl) 순서로 이어서 재생한다.
// 음성은 통화가 끝나고 48시간 뒤 지워지고 그 뒤로는 두 주소 모두 null이다(NFR-12) → "녹음은 지워졌어요".
// 재생할 수 없는 녹음은 건너뛴다. 화면을 나가면 멈춘다.
import { useEffect, useRef, useState } from 'react';
import type { CheckResult } from '../api/client';

const KEEP_MS = 48 * 60 * 60 * 1000;
const DAY_MS = 24 * 60 * 60 * 1000;

type Props = Pick<CheckResult, 'answers' | 'startedAt' | 'durationSec'>;

/** 초 → "4:02" */
const clock = (sec: number) => `${Math.floor(sec / 60)}:${String(sec % 60).padStart(2, '0')}`;

/** 지워지기까지 남은 시간 안내. 끝난 시각을 모르면 명세 문구 그대로 */
function keepNote(startedAt: string | null, durationSec: number | null): string {
  if (!startedAt) return '2일 뒤 지워져요';
  const left = new Date(startedAt).getTime() + (durationSec ?? 0) * 1000 + KEEP_MS - Date.now();
  return left > DAY_MS ? '2일 뒤 지워져요' : '하루 안에 지워져요';
}

export function RecordingCard({ answers, startedAt, durationSec }: Props) {
  const urls = answers.flatMap((a) => [a.questionAudioUrl, a.audioUrl].filter((u): u is string => !!u));
  const audio = useRef<HTMLAudioElement | null>(null);
  const [index, setIndex] = useState<number | null>(null); // 재생 중인 녹음 순번. null = 멈춤

  // 순번이 바뀌면 그 녹음을 튼다. 끝나거나 못 틀면 다음 녹음으로, 마지막이면 멈춘다
  useEffect(() => {
    if (index === null) return;
    const url = urls[index];
    if (!url) {
      setIndex(null);
      return;
    }
    const player = new Audio(url);
    audio.current = player;
    const next = () => setIndex((i) => (i === null || i + 1 >= urls.length ? null : i + 1));
    player.onended = next;
    player.onerror = next;
    player.play().catch(next);
    return () => {
      player.onended = null;
      player.onerror = null;
      player.pause();
    };
    // urls는 그날 결과에서 오고 재생 중에는 바뀌지 않는다
  }, [index]);

  if (urls.length === 0) {
    return (
      <div className="recording" data-empty="true">
        <span className="recording-text">
          <strong>녹음은 지워졌어요</strong>
          <span>녹음은 2일 동안만 들을 수 있어요</span>
        </span>
      </div>
    );
  }

  const playing = index !== null;
  return (
    <button type="button" className="recording" onClick={() => setIndex(playing ? null : 0)}>
      <span className="recording-play" aria-hidden="true">
        {playing ? <PauseMark /> : <PlayMark />}
      </span>
      <span className="recording-text">
        <strong>{playing ? `듣는 중 · ${index + 1} / ${urls.length}` : '녹음 듣기'}</strong>
        <span>
          {durationSec !== null && `${clock(durationSec)} · `}
          {keepNote(startedAt, durationSec)}
        </span>
      </span>
    </button>
  );
}

// 재생 · 멈춤 모양 (목업 G-10). 공용 아이콘에 없어 여기서 그린다
const PlayMark = () => (
  <svg width="12" height="14" viewBox="0 0 12 14" fill="currentColor">
    <path d="M1 1.2v11.6c0 .7.8 1.1 1.4.7l9-5.8a.8.8 0 0 0 0-1.4l-9-5.8C1.8.1 1 .5 1 1.2Z" />
  </svg>
);

const PauseMark = () => (
  <svg width="12" height="14" viewBox="0 0 12 14" fill="currentColor">
    <rect x="1" y="1" width="3.5" height="12" rx="1" />
    <rect x="7.5" y="1" width="3.5" height="12" rx="1" />
  </svg>
);
