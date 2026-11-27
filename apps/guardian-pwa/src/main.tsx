import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { RouterProvider } from 'react-router';
import { router } from './router';
import '@anbu/ui/tokens.css';
import './guardian.css';

const root = document.getElementById('root');
if (!root) throw new Error('#root 요소가 없습니다');

createRoot(root).render(
  <StrictMode>
    <RouterProvider router={router} />
  </StrictMode>,
);

// 홈 화면 설치(PWA)에 필요한 서비스 워커. 범위는 이 앱 주소(/guardian/) 안이다.
// 등록에 실패해도 화면은 그대로 쓸 수 있으므로 무시한다.
if ('serviceWorker' in navigator) {
  navigator.serviceWorker.register(`${import.meta.env.BASE_URL}sw.js`).catch(() => {});
}
