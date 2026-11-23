import { createBrowserRouter, Link, Navigate, useParams } from 'react-router';
import { RequireAuth } from './auth';
import { LoginPage } from './pages/LoginPage';
import { SignupPage } from './pages/SignupPage';
import { SetupDraftProvider } from './setup/draft';
import { SetupStep } from './setup/SetupStep';

// ── 아직 자리만 있는 화면 (다음 PR에서 채운다) ──────────────────────────
function HomePage() {
  return (
    <main className="page">
      <h1>홈</h1>
      <Link to="/result/demo">안부 상세 보기</Link>
    </main>
  );
}

function LinkPage() {
  return (
    <main className="page">
      <h1>폰 연결 (다음 PR)</h1>
      <Link to="/home">홈으로</Link>
    </main>
  );
}

function ResultPage() {
  const { id } = useParams();
  return (
    <main className="page">
      <h1>안부 상세</h1>
      <p>id: {id}</p>
      <Link to="/home">홈으로</Link>
    </main>
  );
}

function NotFoundPage() {
  return (
    <main className="page">
      <h1>없는 화면이에요</h1>
      <Link to="/login">처음으로</Link>
    </main>
  );
}

export const router = createBrowserRouter(
  [
    { index: true, element: <Navigate to="/login" replace /> },
    { path: '/login', element: <LoginPage /> },
    { path: '/signup', element: <SignupPage /> },
    {
      // 아래 화면은 로그인해야 볼 수 있다
      element: <RequireAuth />,
      children: [
        // 설정 (목업 순서): 1 정보 → 2 건강(등록) → 3 약 → 4 안부 시간 → 5 질문 구성 → 6 확인(저장)
        { element: <SetupDraftProvider />, children: [{ path: '/setup/:step', element: <SetupStep /> }] },
        { path: '/link', element: <LinkPage /> },
        { path: '/home', element: <HomePage /> },
        { path: '/result/:id', element: <ResultPage /> },
      ],
    },
    { path: '*', element: <NotFoundPage /> },
  ],
  { basename: '/guardian' },
);
