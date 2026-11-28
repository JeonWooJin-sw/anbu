import { createBrowserRouter, Link, Navigate } from 'react-router';
import { RequireAuth } from './auth';
import { HistoryPage } from './pages/HistoryPage';
import { HomePage } from './pages/HomePage';
import { LinkPage } from './pages/LinkPage';
import { LoginPage } from './pages/LoginPage';
import { ResultPage } from './pages/ResultPage';
import { SettingsEditPage } from './pages/SettingsEditPage';
import { SettingsPage } from './pages/SettingsPage';
import { SignupPage } from './pages/SignupPage';
import { SetupDraftProvider } from './setup/draft';
import { SetupStep } from './setup/SetupStep';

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
        { path: '/history', element: <HistoryPage /> },
        { path: '/settings', element: <SettingsPage /> },
        { path: '/settings/edit/:step', element: <SettingsEditPage /> },
        { path: '/result/:date', element: <ResultPage /> }, // today 또는 YYYY-MM-DD
      ],
    },
    { path: '*', element: <NotFoundPage /> },
  ],
  { basename: '/guardian' },
);
