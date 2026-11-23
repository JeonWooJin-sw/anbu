// G-08 어르신 폰 연결 → G-08b 연결 완료.
// 연결 번호는 설정 조회로 받는다. 만료된 번호는 서버가 새로 내려 주므로(03 §1.1) 5초마다 다시 조회해
// 번호를 바꾸고, 연결이 끝났는지(linked)도 같이 본다. 목업의 QR · 알림/마이크/동의 체크는 서버가 알려 주지 않아 넣지 않는다.
import { Button, Icon } from '@anbu/ui';
import { useEffect, useState } from 'react';
import { Navigate, useNavigate } from 'react-router';
import { guardianApi, type ElderSettings } from '../api/client';
import { errorMessage, isUnauthorized } from '../auth';
import { TopBar } from '../components/form';
import { currentElderId } from '../setup/draft';
import { estimateMinutes } from '../setup/questions';
import { formatCallTime } from '../setup/Step4CallTime';
import { nextCallDay } from '../time';

const POLL_MS = 5000;

/** '482916' → '482 916' */
const spaced = (code: string) => code.replace(/^(\d{3})(\d{3})$/, '$1 $2');

export function LinkPage() {
  const navigate = useNavigate();
  const elderId = currentElderId.get();
  const [settings, setSettings] = useState<ElderSettings | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!elderId) return;
    let stop = false;
    const load = async () => {
      try {
        const s = await guardianApi.getSettings(elderId);
        if (stop) return;
        setSettings(s);
        setError(null);
        if (s.linked) stop = true; // 연결되면 더 묻지 않는다
      } catch (e) {
        if (isUnauthorized(e)) navigate('/login', { replace: true });
        else if (!stop) setError(errorMessage(e));
      }
    };
    void load();
    const timer = setInterval(() => !stop && void load(), POLL_MS);
    return () => {
      stop = true;
      clearInterval(timer);
    };
  }, [elderId, navigate]);

  if (!elderId) return <Navigate to="/home" replace />;
  if (settings?.linked) return <LinkDone settings={settings} />;

  const name = settings?.name ?? '어르신';
  return (
    <main className="page">
      <TopBar onBack={() => navigate('/home')} />
      <div className="page-body">
        <h1 className="title">{`${name} 폰을\n연결해 주세요`}</h1>
        <p className="lead">{name} 폰의 안부 앱에 이 번호를 넣어 주세요</p>

        <section className="code-card" aria-live="polite">
          <span className="code-label">연결 번호</span>
          <strong className="code">{settings?.linkCode ? spaced(settings.linkCode) : '··· ···'}</strong>
          <span className="code-hint">10분 동안 쓸 수 있어요. 지나면 새 번호로 바뀌어요</span>
        </section>

        <p className="link-status">
          <Icon name="device-mobile" size={24} />
          <span>폰 연결</span>
          <em>기다리는 중</em>
        </p>

        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
        <div className="fill" />
        <Button variant="ghost" onClick={() => navigate('/home')}>
          나중에 연결할게요
        </Button>
      </div>
    </main>
  );
}

/** G-08b 연결 완료 */
function LinkDone({ settings }: { settings: ElderSettings }) {
  const navigate = useNavigate();
  const { callTime, totalQuestions } = settings;
  return (
    <main className="page">
      <div className="page-body center">
        <div className="fill" />
        <span className="done-badge">
          <Icon name="check" size={44} />
        </span>
        <h1 className="headline">준비가 끝났어요</h1>
        {callTime && (
          <p className="lead strong">
            {nextCallDay(callTime)} {formatCallTime(callTime)}부터 매일 여쭤봐요
          </p>
        )}
        <p className="summary-pill">
          <Icon name="clock" size={16} />
          질문 {totalQuestions}개 · 약 {estimateMinutes(totalQuestions)}분
        </p>
        <div className="fill" />
        <Button onClick={() => navigate('/home', { replace: true })}>홈으로</Button>
      </div>
    </main>
  );
}
