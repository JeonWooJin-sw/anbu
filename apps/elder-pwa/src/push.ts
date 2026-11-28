// 알림 · 마이크 권한과 웹 푸시 구독 (03 §4.2 푸시 구독 등록).
// 알림을 허용하면 이 기기의 구독을 서버에 등록한다. 서버는 정시 안부 · [지금 보내기] 때 이 구독으로 알림을 보낸다.
import { elderApi } from './api/client';
import { storedValue } from './api/storage';

/**
 * 권한 화면(E-02)에서 [다음]을 눌렀는지. 누르기 전에 새로고침하거나 앱을 나가도 다음에 다시 권한 화면을 보여 준다.
 * 새로 연결하면 지운다(연결 번호 → 권한 화면을 다시 거친다).
 */
export const permissionsDone = storedValue('anbu.elder.permissionsDone');

/** 서버 발송 키(VAPID)의 공개키. 빌드할 때 VITE_VAPID_PUBLIC_KEY로 넣는다(infra/aws/anbu-aws.sh) */
const VAPID_PUBLIC_KEY: string | undefined = import.meta.env.VITE_VAPID_PUBLIC_KEY;

/** 이 브라우저가 웹 푸시를 받을 수 있는지 (키가 없으면 받을 수 없다) */
export const pushSupported = () =>
  Boolean(VAPID_PUBLIC_KEY) && 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window;

export type PermissionState = 'granted' | 'denied' | 'prompt' | 'unsupported';

export function notificationState(): PermissionState {
  if (!pushSupported()) return 'unsupported';
  return Notification.permission === 'default' ? 'prompt' : Notification.permission;
}

/** 마이크 권한. 묻지 않고 알 수 없는 브라우저면 'prompt' */
export async function microphoneState(): Promise<PermissionState> {
  if (!navigator.mediaDevices?.getUserMedia) return 'unsupported';
  try {
    const status = await navigator.permissions.query({ name: 'microphone' as PermissionName });
    return status.state;
  } catch {
    return 'prompt';
  }
}

/** 마이크 허용을 묻는다. 허용되면 바로 끈다(녹음은 통화 때만 한다) */
export async function requestMicrophone(): Promise<PermissionState> {
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    stream.getTracks().forEach((t) => t.stop());
    return 'granted';
  } catch {
    return 'denied';
  }
}

/**
 * 알림 허용을 묻는다. 누른 직후(사용자 동작 안)에 불러야 한다.
 * 허용되면 바로 'granted'를 돌려주고 구독 등록은 뒤에서 한다(푸시 서버를 거쳐 몇 초 걸릴 수 있다).
 */
export async function requestNotifications(): Promise<PermissionState> {
  if (!pushSupported()) return 'unsupported';
  const result = await Notification.requestPermission();
  if (result !== 'granted') return result === 'default' ? 'prompt' : result;
  refreshSubscription(); // 실패해도 다음에 앱을 열 때 다시 등록한다
  return 'granted';
}

/**
 * 이미 허용된 기기면 구독을 다시 등록한다. 앱을 열 때마다 부른다.
 * 브라우저가 구독을 바꾸거나 서버 기록이 지워져도 다음 알림부터 다시 받게 하기 위해서다. 실패는 조용히 넘긴다.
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
  await elderApi.subscribePush({ endpoint, keys: { p256dh: keys.p256dh, auth: keys.auth } });
}
