// G-13 설정 — 어르신 카드 · 설정 항목 · 로그아웃 (03 §3.2 설정 조회).
// 항목을 누르면 설정 단계 화면을 고치기 모드로 연다(SettingsEditPage). 폰은 연결 화면으로 간다.
// 나 · 알림 받기: 알림을 아직 안 물었으면 눌러서 켠다(03 §4.2, #103). 막혔으면 폰 설정에서 풀어야 한다.
// 목업의 잠시 멈추기 · 하루 요약 · 어르신 삭제 · 탈퇴는 명세 · 계약에 없어 넣지 않는다.
import { Icon } from '@anbu/ui';
import { useEffect, useState } from 'react';
import { Navigate, useNavigate } from 'react-router';
import { guardianApi, type ElderSettings } from '../api/client';
import { errorMessage, isUnauthorized } from '../auth';
import { notificationState, requestNotifications, type NotificationState } from '../push';
import { TabBar } from '../components/TabBar';
import { currentElderId } from '../setup/draft';
import { formatCallTime } from '../setup/Step4CallTime';

export function SettingsPage() {
  const navigate = useNavigate();
  const elderId = currentElderId.get();
  const [settings, setSettings] = useState<ElderSettings | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [alerts, setAlerts] = useState<NotificationState>(notificationState);

  useEffect(() => {
    if (!elderId) return;
    guardianApi.getSettings(elderId).then(setSettings, (e: unknown) => {
      if (isUnauthorized(e)) navigate('/login', { replace: true });
      else setError(errorMessage(e));
    });
  }, [elderId, navigate]);

  const logout = () => {
    guardianApi.logout();
    currentElderId.clear();
    navigate('/login', { replace: true });
  };

  if (!elderId) return <Navigate to="/home" replace />;

  const name = settings?.name ?? '';
  const callTime = settings?.callTime ? formatCallTime(settings.callTime) : null;
  const phone = settings ? (settings.linked ? '연결됨' : '연결 전') : '';

  return (
    <main className="page">
      <header className="home-header">
        <h1>설정</h1>
      </header>
      <div className="settings-body">
        <section className="elder-card">
          <span className="elder-avatar">
            <Icon name="user-fill" size={22} />
          </span>
          <span className="elder-text">
            <strong>{name}</strong>
            <span>
              {phone && `폰 ${phone}`}
              {callTime && ` · 매일 ${callTime}`}
            </span>
          </span>
        </section>

        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}

        <h2 className="settings-group">{name}</h2>
        <SettingRow label="정보 · 건강 · 약" onClick={settings ? () => navigate('/settings/edit/1') : undefined} />
        <SettingRow label="안부 시간" value={callTime} onClick={settings ? () => navigate('/settings/edit/4') : undefined} />
        <SettingRow
          label="질문"
          value={settings ? `${settings.totalQuestions}개` : null}
          onClick={settings ? () => navigate('/settings/edit/5') : undefined}
        />
        <SettingRow label={`${name} 폰`} value={phone} onClick={() => navigate('/link')} />

        <h2 className="settings-group">나</h2>
        <SettingRow
          label="알림 받기"
          value={ALERT_LABEL[alerts]}
          onClick={alerts === 'prompt' ? () => void requestNotifications().then(setAlerts) : undefined}
        />
        {alerts === 'denied' && <p className="settings-hint">폰 설정 › 알림에서 안부 알림을 허용해 주세요</p>}

        <button type="button" className="setting-row logout" onClick={logout}>
          로그아웃
        </button>
      </div>
      <TabBar />
    </main>
  );
}

const ALERT_LABEL: Record<NotificationState, string> = {
  granted: '켜짐',
  prompt: '켜기',
  denied: '꺼짐',
  unsupported: '이 브라우저는 못 받아요',
};

/** 설정 한 줄: 이름 · 값 · 화살표. onClick이 없으면 보기만 한다 */
function SettingRow({ label, value, onClick }: { label: string; value?: string | null; onClick?: () => void }) {
  return (
    <button type="button" className="setting-row" onClick={onClick} disabled={!onClick}>
      <span className="setting-label">{label}</span>
      {value && <span className="setting-value">{value}</span>}
      {onClick && <Icon name="caret-right" size={18} />}
    </button>
  );
}
