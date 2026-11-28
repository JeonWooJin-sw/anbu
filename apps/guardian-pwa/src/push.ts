// 보호자 알림 받기 — 알림 허용과 웹 푸시 구독 (03 §4.2 푸시 구독 등록, #103).
// 허용하면 이 기기의 구독을 서버에 등록한다. 서버는 안전 확인 · 미응답 · 주의 알림을 이 구독으로 보낸다(03 §4.3).
// 알림을 거절하거나 받을 수 없는 브라우저여도 앱은 그대로 쓴다.
import { guardianApi } from './api/client';

/** 서버 발송 키(VAPID)의 공개키. 빌드할 때 VITE_VAPID_PUBLIC_KEY로 넣는다(infra/aws/anbu-aws.sh) */
const VAPID_PUBLIC_KEY: string | undefined = import.meta.env.VITE_VAPID_PUBLIC_KEY;

/** granted 켜짐 · prompt 아직 안 물음 · denied 막힘 · unsupported 받을 수 없는 브라우저(또는 키 없음) */
export type NotificationState = 'granted' | 'prompt' | 'denied' | 'unsupported';

const pushSupported = () =>
  Boolean(VAPID_PUBLIC_KEY) && 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window;

export function notificationState(): NotificationState {
  if (!pushSupported()) return 'unsupported';
  return Notification.permission === 'default' ? 'prompt' : Notification.permission;
}

/** 알림 허용을 묻는다. 버튼을 누른 직후(사용자 동작 안)에 불러야 한다. 구독 등록은 뒤에서 한다 */
export async function requestNotifications(): Promise<NotificationState> {
  if (!pushSupported()) return 'unsupported';
  const result = await Notification.requestPermission();
  if (result !== 'granted') return result === 'default' ? 'prompt' : result;
  refreshSubscription();
  return 'granted';
}

/**
 * 이미 허용한 기기면 구독을 다시 등록한다. 로그인한 뒤 홈을 열 때마다 부른다.
 * 다른 보호자 계정으로 로그인했거나 브라우저가 구독을 바꿔도 이 계정으로 다시 받게 하기 위해서다. 실패는 조용히 넘긴다.
 */
export function refreshSubscription(): void {
  if (notificationState() === 'granted') subscribe().catch((e: unknown) => console.warn('푸시 구독 등록 실패', e));
}

async function subscribe(): Promise<void> {
  const registration = await navigator.serviceWorker.ready; // main.tsx에서 등록한 sw.js
  const subscription =
    (await registration.pushManager.getSubscription()) ??
    (await registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: VAPID_PUBLIC_KEY }));
  const { endpoint, keys } = subscription.toJSON();
  if (!endpoint || !keys?.p256dh || !keys.auth) return;
  await guardianApi.subscribePush({ endpoint, keys: { p256dh: keys.p256dh, auth: keys.auth } });
}
