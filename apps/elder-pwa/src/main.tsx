import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import '@anbu/ui/tokens.css';

// 빈 첫 화면. 연결 번호 입력 · 통화 화면은 다음 PR에서 채운다.
function App() {
  return (
    <main>
      <h1>안부</h1>
    </main>
  );
}

const root = document.getElementById('root');
if (!root) throw new Error('#root 요소가 없습니다');

createRoot(root).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
