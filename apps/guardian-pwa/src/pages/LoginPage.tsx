// G-01 로그인. 성공하면 등록한 고령자가 있으면 홈, 없으면 설정 1/6으로 간다.
import { Button } from '@anbu/ui';
import { useState, type FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router';
import { accessToken, guardianApi } from '../api/client';
import { ApiError, ErrorCode } from '../api/http';
import { emailError, errorMessage, isEmail } from '../auth';
import { Logo, TextField } from '../components/form';

/** 로컬 개발 서버(pnpm dev)에서만 쓰는 테스트 계정. 실제 비밀이 아니며 배포 빌드에는 들어가지 않는다 */
const TEST_ACCOUNT = { email: 'test-guardian@example.com', password: 'anbu1234', name: '테스트 보호자' };

/** 테스트 계정으로 로그인한다. 아직 가입하지 않아 401이면 가입한 뒤 다시 로그인한다 */
async function loginAsTestAccount() {
  const { email, password } = TEST_ACCOUNT;
  try {
    await guardianApi.login({ email, password });
  } catch (err) {
    if (!(err instanceof ApiError && err.code === ErrorCode.UNAUTHORIZED)) throw err;
    await guardianApi.signUp(TEST_ACCOUNT);
    await guardianApi.login({ email, password });
  }
}

export function LoginPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  if (accessToken.get()) return <Navigate to="/home" replace />;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await guardianApi.login({ email: email.trim(), password });
      navigate(await nextAfterLogin(), { replace: true });
    } catch (err) {
      setError(
        err instanceof ApiError && err.code === ErrorCode.UNAUTHORIZED
          ? '이메일이나 비밀번호가 맞지 않아요.'
          : errorMessage(err),
      );
    } finally {
      setBusy(false);
    }
  };

  const testLogin = async () => {
    setBusy(true);
    setError(null);
    try {
      await loginAsTestAccount();
      navigate(await nextAfterLogin(), { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <main className="page">
      <form className="page-body login" onSubmit={submit} noValidate>
        {import.meta.env.DEV && (
          <button
            type="button"
            className="text-button dev-login"
            aria-label="테스트 계정으로 바로 로그인"
            disabled={busy}
            onClick={testLogin}
          >
            dev
          </button>
        )}
        <Logo />
        <h1 className="headline">{'매일 듣는\n부모님 안부'}</h1>
        <p className="lead">AI가 매일 여쭙고 정리해 드려요</p>

        <div className="fields">
          <TextField
            label="이메일"
            type="email"
            autoComplete="email"
            inputMode="email"
            placeholder="anbu@example.com"
            error={emailError(email)}
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
          <TextField
            label="비밀번호"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </div>

        <div className="fill" />
        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
        <Button type="submit" disabled={busy || !isEmail(email) || !password}>
          로그인
        </Button>
        <p className="switch">
          처음이세요? <Link to="/signup">회원가입</Link>
        </p>
      </form>
    </main>
  );
}

/** 로그인 직후 갈 곳: 등록한 고령자가 있으면 홈, 없으면 설정 시작 */
export async function nextAfterLogin(): Promise<string> {
  try {
    const { elders } = await guardianApi.listElders();
    return elders.length > 0 ? '/home' : '/setup/1';
  } catch {
    return '/setup/1';
  }
}
