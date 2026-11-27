// 서비스 워커. 지금은 홈 화면 설치(PWA)를 위해 등록만 한다 (G08).
// 화면·API를 캐시하지 않는다. 늘 서버의 최신 화면을 쓴다 (02-design §4.1: index.html · sw.js 캐시 안 함).
// 푸시 받기(push) · 알림 누르기(notificationclick)는 푸시 작업(G09)에서 여기에 붙인다.

// 새 버전이 오면 기다리지 않고 바로 바꾼다
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()));
