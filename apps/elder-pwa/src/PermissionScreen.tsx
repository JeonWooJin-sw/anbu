// E-02 권한 — 연결 번호 입력 뒤 알림 · 마이크 허용을 한 화면에서 받는다. 남은 것만 [허용] 버튼으로 보인다.
// 보호자가 어르신 폰에서 함께 하는 화면이라 보통 글자 크기(연결 번호 화면과 같다). 거절해도 [다음]으로 넘어간다.
import { Button, Icon, type IconName } from '@anbu/ui';
import { useEffect, useState } from 'react';
import {
  microphoneState,
  notificationState,
  requestMicrophone,
  requestNotifications,
  type PermissionState,
} from './push';

const STATE_TEXT: Partial<Record<PermissionState, string>> = {
  denied: '꺼져 있어요 · 폰 설정에서 켜 주세요',
  unsupported: '이 브라우저는 쓸 수 없어요',
};

export function PermissionScreen({ onDone }: { onDone: () => void }) {
  const [notify, setNotify] = useState<PermissionState>(notificationState);
  const [mic, setMic] = useState<PermissionState>('prompt');

  useEffect(() => {
    void microphoneState().then(setMic);
  }, []);

  return (
    <main className="screen link">
      <h1 className="link-title">{'알림과 마이크를\n허용해 주세요'}</h1>
      <PermissionRow
        icon="bell"
        title="알림"
        sub="안부 전화가 오면 알려요"
        state={notify}
        onAllow={() => requestNotifications().then(setNotify, () => setNotify(notificationState()))}
      />
      <PermissionRow
        icon="microphone-fill"
        title="마이크"
        sub="목소리로 대답해요"
        state={mic}
        onAllow={() => requestMicrophone().then(setMic)}
      />
      <div className="fill" />
      <Button onClick={onDone}>다음</Button>
    </main>
  );
}

interface PermissionRowProps {
  icon: IconName;
  title: string;
  sub: string;
  state: PermissionState;
  /** 권한을 묻고 결과를 반영한다. 끝나면(팝업을 닫아도) 다시 누를 수 있다 */
  onAllow: () => Promise<void>;
}

function PermissionRow({ icon, title, sub, state, onAllow }: PermissionRowProps) {
  const [asking, setAsking] = useState(false); // 팝업이 떠 있는 동안 두 번 눌림 방지
  return (
    <section className="permission-row">
      <span className="permission-icon">
        <Icon name={icon} size={22} />
      </span>
      <span className="permission-text">
        <strong>{title}</strong>
        <span>{STATE_TEXT[state] ?? sub}</span>
      </span>
      {state === 'granted' && (
        <span className="permission-done">
          <Icon name="check" size={16} />
          허용됨
        </span>
      )}
      {state === 'prompt' && (
        <button
          type="button"
          className="permission-allow"
          disabled={asking}
          onClick={() => {
            setAsking(true);
            void onAllow().finally(() => setAsking(false));
          }}
        >
          허용
        </button>
      )}
    </section>
  );
}
