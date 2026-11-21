import { createBrowserRouter, Link, Navigate, useParams } from 'react-router';

// 빈 라우트 뼈대. 실제 화면은 다음 PR에서 채운다.
// 설정 단계 구성(n/6)은 미결 Q-28이라 단계 번호만 둔다.
export const SETUP_STEPS = 6;

function LoginPage() {
  return (
    <main>
      <h1>로그인 (자리만)</h1>
      <Link to="/setup/1">설정 시작</Link>
    </main>
  );
}

function SetupPage() {
  const step = Number(useParams().step);
  if (!Number.isInteger(step) || step < 1 || step > SETUP_STEPS) {
    return <Navigate to="/setup/1" replace />;
  }
  const next = step < SETUP_STEPS ? `/setup/${step + 1}` : '/home';
  return (
    <main>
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
    <main>
      <h1>홈</h1>
      <Link to="/result/demo">안부 상세 보기</Link>
    </main>
  );
}

function ResultPage() {
  const { id } = useParams();
  return (
    <main>
      <h1>안부 상세</h1>
      <p>id: {id}</p>
      <Link to="/home">홈으로</Link>
    </main>
  );
}

function NotFoundPage() {
  return (
    <main>
      <h1>없는 화면이에요</h1>
      <Link to="/login">처음으로</Link>
    </main>
  );
}

export const router = createBrowserRouter(
  [
    { index: true, element: <Navigate to="/login" replace /> },
    { path: '/login', element: <LoginPage /> },
    { path: '/setup/:step', element: <SetupPage /> },
    { path: '/home', element: <HomePage /> },
    { path: '/result/:id', element: <ResultPage /> },
    { path: '*', element: <NotFoundPage /> },
  ],
  { basename: '/guardian' },
);
