import { createBrowserRouter, Link, Navigate, useParams } from 'react-router';
import { RequireAuth } from './auth';
import { LoginPage } from './pages/LoginPage';
import { SignupPage } from './pages/SignupPage';

// 설정 단계 (목업 순서): 1 정보 → 2 건강(등록) → 3 약 → 4 안부 시간 → 5 질문 구성 → 6 확인(저장)
export const SETUP_STEPS = 6;

// ── 아직 자리만 있는 화면 (다음 PR에서 채운다) ──────────────────────────
function SetupPage() {
  const step = Number(useParams().step);
  if (!Number.isInteger(step) || step < 1 || step > SETUP_STEPS) {
    return <Navigate to="/setup/1" replace />;
  }
  const next = step < SETUP_STEPS ? `/setup/${step + 1}` : '/home';
  return (
    <main className="page">
      <h1>
        설정 {step}/{SETUP_STEPS}
      </h1>
      {step > 1 && <Link to={`/setup/${step - 1}`}>이전</Link>}{' '}
      <Link to={next}>{step < SETUP_STEPS ? '다음' : '완료'}</Link>
    </main>
  );
}

function HomePage() {
  return (
    <main className="page">
      <h1>홈</h1>
      <Link to="/result/demo">안부 상세 보기</Link>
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
        { path: '/setup/:step', element: <SetupPage /> },
        { path: '/home', element: <HomePage /> },
        { path: '/result/:id', element: <ResultPage /> },
      ],
    },
    { path: '*', element: <NotFoundPage /> },
  ],
  { basename: '/guardian' },
);
