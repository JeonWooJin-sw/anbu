// 고령자 앱 서비스 워커. 홈 화면 설치(G08)와 안부 전화 알림(G09).
// 화면·API를 캐시하지 않는다. 늘 서버의 최신 화면을 쓴다 (02-design §4.1: index.html · sw.js 캐시 안 함).

// 새 버전이 오면 기다리지 않고 바로 바꾼다
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()));

// 안부 전화 알림 { title, body, sessionId, url } (계약 ElderCallPushPayload, 03 §4.2)을 띄운다.
// 같은 tag라 여러 번 와도(재알림) 알림은 하나만 남는다. 열려 있는 앱에는 세션을 다시 확인하라고 알린다.
self.addEventListener('push', (event) => {
  const data = event.data ? event.data.json() : {};
  event.waitUntil(
    Promise.all([
      self.registration.showNotification(data.title || '안부 전화가 왔어요', {
        body: data.body || '눌러서 받아 주세요',
        icon: 'icon-192.png',
        badge: 'icon-192.png',
        tag: 'anbu-call',
        renotify: true,
        requireInteraction: true,
      }),
      tellClients(),
    ]),
  );
});

// 알림을 누르면 앱을 연다. 이미 열려 있으면 그 창을 앞으로 가져온다.
// 고령자 앱은 화면마다 주소가 따로 없어서, 앱이 열리면 현재 세션 조회로 안부 전화 화면을 띄운다.
self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windows) => {
      const open = windows.find((w) => w.url.startsWith(self.registration.scope));
      if (open) return open.focus().then(() => open.postMessage({ type: 'check-session' }));
      return self.clients.openWindow(self.registration.scope);
    }),
  );
});

function tellClients() {
  return self.clients
    .matchAll({ type: 'window', includeUncontrolled: true })
    .then((windows) => windows.forEach((w) => w.postMessage({ type: 'check-session' })));
}
