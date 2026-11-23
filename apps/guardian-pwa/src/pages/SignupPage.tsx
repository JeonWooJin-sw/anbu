// G-01b 회원가입. 인증 메일 없이 가입 → 바로 로그인 → 설정 1/6.
// 목업은 이메일 · 비밀번호만 받지만, 계약(03-spec 회원가입 API)은 보호자 이름(name)이 필수라 칸을 하나 더 둔다.
import { Button } from '@anbu/ui';
import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router';
import { guardianApi } from '../api/client';
import { ApiError, ErrorCode } from '../api/http';
import { emailError, errorMessage, isEmail } from '../auth';
import { CheckRow, TextField, TopBar } from '../components/form';

const MIN_PASSWORD = 8;

/**
 * 이미 가입한 이메일인지: 백엔드는 400 VALIDATION_FAILED + details.fields.email로 알려 준다
 * (Q-22 미정이라 새 오류 코드 없음). 이메일 형식은 화면에서 먼저 막으므로 email 칸 오류는 중복으로 본다.
 */
function isTakenEmail(e: unknown): boolean {
  if (!(e instanceof ApiError) || e.code !== ErrorCode.VALIDATION_FAILED) return false;
  const fields = e.details.fields;
  return typeof fields === 'object' && fields !== null && 'email' in fields;
}

export function SignupPage() {
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [agreed, setAgreed] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [takenEmail, setTakenEmail] = useState<string | null>(null); // 서버가 이미 가입했다고 한 이메일
  const [busy, setBusy] = useState(false);

  const shortPassword = password.length > 0 && password.length < MIN_PASSWORD;
  const ready =
    name.trim() && isEmail(email) && takenEmail !== email.trim() && password.length >= MIN_PASSWORD && agreed;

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
      if (isTakenEmail(err)) setTakenEmail(email.trim());
      else setError(errorMessage(err));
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
            error={emailError(email) ?? (takenEmail === email.trim() ? '이미 가입한 이메일이에요' : null)}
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
