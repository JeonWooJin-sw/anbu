// G-01b 회원가입. 인증 메일 없이 가입 → 바로 로그인 → 설정 1/6.
// 목업은 이메일 · 비밀번호만 받지만, 계약(03-spec 회원가입 API)은 보호자 이름(name)이 필수라 칸을 하나 더 둔다.
import { Button } from '@anbu/ui';
import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router';
import { guardianApi } from '../api/client';
import { emailError, errorMessage, isEmail } from '../auth';
import { CheckRow, TextField, TopBar } from '../components/form';

const MIN_PASSWORD = 8;

export function SignupPage() {
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [agreed, setAgreed] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const shortPassword = password.length > 0 && password.length < MIN_PASSWORD;
  const ready = name.trim() && isEmail(email) && password.length >= MIN_PASSWORD && agreed;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!ready) return;
    setBusy(true);
    setError(null);
    try {
      const body = { email: email.trim(), password, name: name.trim() };
      await guardianApi.signUp(body);
      await guardianApi.login({ email: body.email, password });
      navigate('/setup/1', { replace: true });
    } catch (err) {
      // 이메일 중복 오류 코드는 아직 미정(Q-22)이라 공통 문구를 쓴다
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <main className="page">
      <TopBar onBack={() => navigate('/login')} />
      <form className="page-body" onSubmit={submit} noValidate>
        <h1 className="title">{'이메일과 비밀번호만\n있으면 돼요'}</h1>

        <div className="fields">
          <TextField
            label="내 이름"
            autoComplete="name"
            placeholder="김민지"
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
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
            autoComplete="new-password"
            hint={`${MIN_PASSWORD}자 이상`}
            error={shortPassword ? `${MIN_PASSWORD}자 이상 입력해 주세요` : null}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </div>

        <div className="fill" />
        <CheckRow
          checked={agreed}
          onChange={setAgreed}
          title="이용 약관에 동의해요 (필수)"
          sub="안부는 의료·응급 서비스가 아니에요"
        />
        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
        <Button type="submit" disabled={busy || !ready}>
          가입하고 시작하기
        </Button>
      </form>
    </main>
  );
}
