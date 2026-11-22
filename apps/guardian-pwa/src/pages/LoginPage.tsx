// G-01 로그인. 성공하면 등록한 고령자가 있으면 홈, 없으면 설정 1/6으로 간다.
import { Button } from '@anbu/ui';
import { useState, type FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router';
import { accessToken, guardianApi } from '../api/client';
import { ApiError, ErrorCode } from '../api/http';
import { emailError, errorMessage, isEmail } from '../auth';
import { Logo, TextField } from '../components/form';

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

  return (
    <main className="page">
      <form className="page-body login" onSubmit={submit} noValidate>
        <Logo />
        <h1 className="headline">{'매일 듣는\n부모님 안부'}</h1>
        <p className="lead">AI가 매일 여쭙고 정리해 드려요</p>

        <div className="fields">
          <TextField
            label="이메일"
            type="email"
            autoComplete="email"
            inputMode="email"
            placeholder="minji@example.com"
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
