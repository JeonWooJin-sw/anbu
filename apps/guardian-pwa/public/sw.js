// 보호자 앱 서비스 워커. 홈 화면 설치(G08)와 보호자 알림(G09, #103).
// 화면·API를 캐시하지 않는다. 늘 서버의 최신 화면을 쓴다 (02-design §4.1: index.html · sw.js 캐시 안 함).

// 새 버전이 오면 기다리지 않고 바로 바꾼다
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()));

// 보호자 알림 { title, body, type, elderId, date, url } (계약 GuardianAlertPushPayload, 03 §4.2 · §4.3)을 띄운다.
// title은 안전 확인 · 미응답 · 주의, body는 서버가 채운 문장이다. 알림마다 따로 남긴다.
self.addEventListener('push', (event) => {
  const data = event.data ? event.data.json() : {};
  event.waitUntil(
    self.registration.showNotification(data.title || '안부', {
      body: data.body || '',
      icon: 'icon-192.png',
      badge: 'icon-192.png',
      data: { url: data.url },
      requireInteraction: data.type === 'DANGER', // 안전 확인은 누를 때까지 남긴다
    }),
  );
});

// 알림을 누르면 그날 안부 상세(url: /guardian/result/{date})를 연다.
// 앱이 이미 열려 있으면 그 창을 앞으로 가져와 그 화면으로 옮긴다.
self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const url = new URL(event.notification.data?.url || self.registration.scope, self.location.origin).href;
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windows) => {
      const open = windows.find((w) => w.url.startsWith(self.registration.scope));
      if (!open) return self.clients.openWindow(url);
      // 이 서비스 워커가 아직 맡지 않은 창은 옮길 수 없다 → 새 창으로 연다
      return open
        .focus()
        .then((w) => (w || open).navigate(url))
        .catch(() => self.clients.openWindow(url));
    }),
  );
});
