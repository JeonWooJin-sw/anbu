// G-09 홈 — 오늘 안부 상태와 [지금 보내기] (G-09a 연결 전 · G-09b 안부 전 · 안부 뒤).
// 고령자 목록(GET /elders)의 오늘 상태로 카드를 고른다. 목업의 이번 주 · 어제 카드 · 아래 탭 · 어르신 바꾸기는 이번 범위 밖.
import { Button, Icon } from '@anbu/ui';
import { useCallback, useEffect, useState } from 'react';
import { Navigate, useNavigate } from 'react-router';
import { guardianApi, type ElderList } from '../api/client';
import { SessionStatus } from '../api/generated/enums';
import { errorMessage, isUnauthorized } from '../auth';
import { currentElderId } from '../setup/draft';
import { formatCallTime } from '../setup/Step4CallTime';
import { formatDuration, minutesUntil } from '../time';

type Elder = ElderList['elders'][number];

export function HomePage() {
  const navigate = useNavigate();
  const [elder, setElder] = useState<Elder | null | undefined>(undefined); // undefined = 불러오는 중, null = 없음
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const fail = useCallback(
    (e: unknown) => (isUnauthorized(e) ? navigate('/login', { replace: true }) : setError(errorMessage(e))),
    [navigate],
  );

  const load = useCallback(async () => {
    try {
      const { elders } = await guardianApi.listElders();
      const found = elders.find((x) => x.elderId === currentElderId.get()) ?? elders[0] ?? null;
      if (found) currentElderId.set(found.elderId);
      setElder(found);
    } catch (e) {
      fail(e);
    }
  }, [fail]);

  useEffect(() => {
    void load();
  }, [load]);

  const ringNow = async () => {
    if (!elder) return;
    setBusy(true);
    setError(null);
    try {
      await guardianApi.ringNow(elder.elderId);
      setNotice(`${elder.name} 폰으로 안부 전화를 보냈어요. 받으시면 시작돼요`);
      await load();
    } catch (e) {
      fail(e);
    } finally {
      setBusy(false);
    }
  };

  const logout = () => {
    guardianApi.logout();
    currentElderId.clear();
    navigate('/login', { replace: true });
  };

  if (elder === null) return <Navigate to="/setup/1" replace />;

  return (
    <main className="page home">
      <header className="home-header">
        <h1>{elder?.name ?? ''}</h1>
        <button type="button" className="text-button" onClick={logout}>
          로그아웃
        </button>
      </header>
      <div className="home-body">
        {elder && <TodayCard elder={elder} busy={busy} onRingNow={ringNow} onLink={() => navigate('/link')} onDetail={() => navigate('/result/today')} />}
        {notice && <p className="home-notice">{notice}</p>}
        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
      </div>
    </main>
  );
}

interface TodayCardProps {
  elder: Elder;
  busy: boolean;
  onRingNow: () => void;
  onLink: () => void;
  onDetail: () => void;
}

/** 오늘 상태 카드 — 연결 전 / 예정 / 안부 중 / 끝남 / 받지 않음 */
function TodayCard({ elder, busy, onRingNow, onLink, onDetail }: TodayCardProps) {
  const ringButton = (
    <Button variant="secondary" disabled={busy} onClick={onRingNow}>
      지금 보내기
    </Button>
  );

  if (!elder.linked) {
    return (
      <section className="card">
        <h2 className="card-title">{elder.name} 폰을 연결해 주세요</h2>
        <p className="card-sub">연결해야 안부를 여쭐 수 있어요</p>
        <Button onClick={onLink}>폰 연결하기</Button>
      </section>
    );
  }

  switch (elder.todayStatus) {
    case SessionStatus.COMPLETED:
    case SessionStatus.PARTIAL:
      return (
        <section className="card">
          <p className="card-meta">오늘 안부</p>
          <h2 className="card-title">{elder.todayOneLine ?? '오늘 안부를 마쳤어요'}</h2>
          <Button variant="secondary" icon={<Icon name="caret-right" size={20} />} onClick={onDetail}>
            자세히 보기
          </Button>
        </section>
      );
    case SessionStatus.IN_PROGRESS:
      return (
        <section className="card">
          <p className="card-meta">지금</p>
          <h2 className="card-title">안부를 여쭙고 있어요</h2>
        </section>
      );
    case SessionStatus.NO_ANSWER:
      return (
        <section className="card">
          <p className="card-meta">오늘 안부</p>
          <h2 className="card-title">안부 전화를 받지 않으셨어요</h2>
          {ringButton}
        </section>
      );
    default: {
      // WAITING — 정시 전이거나, 보냈는데 아직 받지 않으심
      const left = elder.callTime ? minutesUntil(elder.callTime) : null;
      return (
        <section className="card">
          <p className="card-meta">
            <Icon name="clock" size={16} />
            예정{elder.callTime && ` · 오늘 ${formatCallTime(elder.callTime)}`}
          </p>
          <h2 className="card-title">{left !== null ? `${formatDuration(left)} 뒤에 여쭤봐요` : '받으시길 기다리고 있어요'}</h2>
          {ringButton}
        </section>
      );
    }
  }
}
