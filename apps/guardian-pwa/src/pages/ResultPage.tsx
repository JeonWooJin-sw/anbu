// G-10 안부 상세 — 그날 결과(GET .../checks?date=)의 요약과 질문별 대답 · 판정.
// /result/today 또는 /result/YYYY-MM-DD (한국 날짜). 통화가 끝났으면 요약 아래에 녹음 듣기(RecordingCard)를 둔다.
import { Icon } from '@anbu/ui';
import { useEffect, useState } from 'react';
import { Navigate, useNavigate, useParams } from 'react-router';
import { guardianApi, type CheckResult } from '../api/client';
import { SessionStatus } from '../api/generated/enums';
import { errorMessage, isUnauthorized } from '../auth';
import { TopBar } from '../components/form';
import { RecordingCard } from '../components/RecordingCard';
import { answerVerdict, CATEGORY_LABEL, isUnrecognized, RESULT_LABEL } from '../results';
import { currentElderId } from '../setup/draft';
import { formatClock, formatDateTitle, formatDuration, seoulToday } from '../time';

const DATE = /^\d{4}-\d{2}-\d{2}$/;

/** 아직 대답이 없는 상태별 안내 */
const STATUS_MESSAGE: Partial<Record<CheckResult['status'], string>> = {
  [SessionStatus.WAITING]: '아직 안부를 여쭙기 전이에요',
  [SessionStatus.IN_PROGRESS]: '지금 안부를 여쭙고 있어요',
  [SessionStatus.NO_ANSWER]: '안부 전화를 받지 않으셨어요',
};

export function ResultPage() {
  const navigate = useNavigate();
  const param = useParams().date ?? 'today';
  const date = param === 'today' ? seoulToday() : param;
  const elderId = currentElderId.get();
  const [result, setResult] = useState<CheckResult | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!elderId || !DATE.test(date)) return;
    let alive = true;
    guardianApi.getCheckResult(elderId, date).then(
      (r) => alive && setResult(r),
      (e: unknown) => {
        if (isUnauthorized(e)) navigate('/login', { replace: true });
        else if (alive) setError(errorMessage(e));
      },
    );
    return () => {
      alive = false;
    };
  }, [elderId, date, navigate]);

  if (!elderId || !DATE.test(date)) return <Navigate to="/home" replace />;

  return (
    <main className="page">
      <TopBar onBack={() => navigate('/home')} title={formatDateTitle(date)} />
      {error && (
        <p className="form-error result-error" role="alert">
          {error}
        </p>
      )}
      {result && <ResultBody elderId={elderId} result={result} />}
    </main>
  );
}

function ResultBody({ elderId, result }: { elderId: string; result: CheckResult }) {
  const { date, status, startedAt, durationSec, oneLine, summary, answers } = result;
  // 판정 틀림을 표시한 질문 번호 (KPI 분류 오류 비율). 이 화면에 있는 동안만 기억한다
  const [marked, setMarked] = useState<ReadonlySet<number>>(new Set());
  const markWrong = (questionNo: number) =>
    void guardianApi
      .markWrongResult(elderId, date, questionNo)
      .then(() => setMarked((m) => new Set(m).add(questionNo)), () => undefined);
  const session = result.result ? RESULT_LABEL[result.result] : null;
  const ended = status === SessionStatus.COMPLETED || status === SessionStatus.PARTIAL;

  return (
    <>
      <section className="result-head">
        <p className="card-meta">
          {startedAt ? formatClock(startedAt) : '통화 전'}
          {durationSec !== null && ` · ${formatDuration(Math.max(1, Math.round(durationSec / 60)))}`}
          {status === SessionStatus.PARTIAL && ' · 중간에 끝났어요'}
        </p>
        <h1 className="title">{oneLine ?? STATUS_MESSAGE[status] ?? '오늘 안부 결과'}</h1>
        {session && (
          <span className="verdict" data-tone={session.tone}>
            {session.tone === 'danger' && <Icon name="warning-circle-fill" size={16} />}
            {session.label}
          </span>
        )}
        {summary && (
          <>
            <p className="result-summary">{summary}</p>
            <p className="ai-note">
              <Icon name="sparkle-fill" size={14} />
              대답으로만 쓴 AI 요약이에요
            </p>
          </>
        )}
        {ended && answers.length > 0 && (
          <RecordingCard answers={answers} startedAt={startedAt} durationSec={durationSec} />
        )}
      </section>

      {answers.length > 0 && (
        <section className="answers">
          <h2 className="answers-title">
            질문별 대답 <em>{answers.length}</em>
          </h2>
          <ul>
            {answers.map((a, i) => {
              const c = CATEGORY_LABEL[a.category];
              const r = answerVerdict(a);
              return (
                <li key={i} className="answer">
                  <p className="answer-head">
                    <span className="answer-icon">
                      <Icon name={c.icon} size={16} />
                    </span>
                    <span className="answer-category">{c.label}</span>
                    <span className="verdict" data-tone={r.tone}>
                      {r.tone === 'danger' && <Icon name="warning-circle-fill" size={14} />}
                      {r.label}
                    </span>
                  </p>
                  <p className="answer-question">{a.question}</p>
                  <p className="answer-text" data-empty={!a.answer || isUnrecognized(a)}>
                    {!a.answer
                      ? '대답을 알아듣지 못했어요'
                      : isUnrecognized(a)
                        ? `“${a.answer}” · 잘 알아듣지 못했어요`
                        : `“${a.answer}”`}
                  </p>
                  {a.result !== null &&
                    (marked.has(a.questionNo) ? (
                      <p className="answer-wrong">판정이 틀렸다고 알려 주셨어요</p>
                    ) : (
                      <button type="button" className="answer-wrong" onClick={() => markWrong(a.questionNo)}>
                        판정이 틀렸어요
                      </button>
                    ))}
                </li>
              );
            })}
          </ul>
        </section>
      )}
    </>
  );
}
