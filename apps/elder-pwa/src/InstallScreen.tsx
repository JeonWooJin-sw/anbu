// E-00 홈 화면에 추가 — 브라우저 탭에서 처음 열었을 때 보호자가 어르신 폰에 앱을 설치하도록 돕는다.
// 홈 화면 앱으로 열었거나 이미 연결된 폰에서는 나오지 않는다(App). 브라우저별 3단계, 삼성 인터넷이면 그 탭부터.
import { Button, Icon, type IconName } from '@anbu/ui';
import { useState } from 'react';

type Browser = 'samsung' | 'chrome';

const STEPS: Record<Browser, { text: string; icon: IconName }[]> = {
  samsung: [
    { text: '메뉴 누르기', icon: 'list' },
    { text: '‘현재 페이지 추가’', icon: 'plus-circle' },
    { text: '‘홈 화면’ 고르기', icon: 'house' },
  ],
  chrome: [
    { text: '오른쪽 위 ⋮ 누르기', icon: 'list' },
    { text: '‘홈 화면에 추가’', icon: 'plus-circle' },
    { text: '‘설치’ 누르기', icon: 'house' },
  ],
};

const TABS: { value: Browser; label: string }[] = [
  { value: 'samsung', label: '삼성 인터넷' },
  { value: 'chrome', label: '크롬' },
];

/** 홈 화면 앱으로 열렸는지 (설치한 앱이면 안내가 필요 없다) */
export const isInstalledApp = () =>
  window.matchMedia('(display-mode: standalone)').matches ||
  (navigator as Navigator & { standalone?: boolean }).standalone === true;

export function InstallScreen({ onNext }: { onNext: () => void }) {
  const [browser, setBrowser] = useState<Browser>(() =>
    navigator.userAgent.includes('SamsungBrowser') ? 'samsung' : 'chrome',
  );

  return (
    <main className="screen link">
      <h1 className="link-title">홈 화면에 추가해 주세요</h1>
      <div className="install-tabs" role="tablist">
        {TABS.map((t) => (
          <button
            key={t.value}
            type="button"
            role="tab"
            aria-selected={browser === t.value}
            className="install-tab"
            onClick={() => setBrowser(t.value)}
          >
            {t.label}
          </button>
        ))}
      </div>
      <ol className="install-steps">
        {STEPS[browser].map((s, i) => (
          <li key={s.text}>
            <span className="install-no">{i + 1}</span>
            <span className="install-text">{s.text}</span>
            <span className="install-icon">
              <Icon name={s.icon} size={20} />
            </span>
          </li>
        ))}
      </ol>
      <div className="fill" />
      <p className="install-note">
        <Icon name="check-circle-fill" size={16} />
        이 폰에서 알림 · 마이크를 쓸 수 있어요
      </p>
      <Button onClick={onNext}>다음</Button>
    </main>
  );
}
