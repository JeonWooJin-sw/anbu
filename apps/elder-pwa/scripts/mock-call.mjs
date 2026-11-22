#!/usr/bin/env node
// 고령자 통화 흐름 확인용 목 서버 (개발 전용). Node 표준 라이브러리만 쓴다.
// Prism(pnpm mock)은 매번 같은 답만 줘서 RETRY · END를 못 본다. 이 서버는 정해진 순서로 답한다.
//
//   pnpm --filter @anbu/elder-pwa mock:call            8080에서 실행 (pnpm mock과 동시에 못 띄움)
//   DANGER=1 pnpm --filter @anbu/elder-pwa mock:call   1번 대답에서 위험 종료 안내로 끝남
//
// 순서: 1번 → 2번(첫 대답은 RETRY) → 3번(첫 요청은 503, 재시도하면 END) → 종료(COMPLETED)
// 종료 뒤 첫 조회는 '세션 없음'(대기 화면), 그다음 조회부터 새 세션 (보호자가 '지금 안부 보내기'를 누른 셈).
// 질문 음성은 신호음(띵동)이다. 받은 녹음은 저장하지 않고 크기만 로그에 남긴다.
import { randomUUID } from 'node:crypto';
import { createServer } from 'node:http';

const PORT = Number(process.env.PORT ?? 8080);
const DANGER = process.env.DANGER === '1';

const QUESTIONS = ['어젯밤 잠은 잘 주무셨어요?', '오늘 아침은 드셨어요?', '오늘 기분은 어떠세요?'];
const RETRY_TEXT = '한 번 더 말씀해 주세요.';
const DANGER_TEXT = '말씀해 주셔서 고마워요. 보호자께 바로 알려 드릴게요.';
const BEEP = beepWav().toString('base64');

let session = newSession();
let idleOnce = false; // 종료 직후 한 번은 '세션 없음'

function newSession() {
  return { id: randomUUID(), status: 'WAITING', answered: new Set(), failedOnce: false };
}

const question = (no) => ({ no, text: QUESTIONS[no - 1], audio: BEEP });
const notice = (text) => ({ text, audio: BEEP });
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

createServer(async (req, res) => {
  const { pathname } = new URL(req.url, 'http://localhost');
  const send = (status, body) => {
    console.log(`${req.method} ${pathname} → ${status}`);
    res.writeHead(status, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify(body));
  };
  const fail = (status, code) =>
    send(status, { error: { code, message: code, requestId: randomUUID(), details: {} } });

  if (!req.headers.authorization?.startsWith('Bearer ')) return fail(401, 'UNAUTHORIZED');

  // 현재 세션
  if (req.method === 'GET' && pathname === '/api/elder/sessions/current') {
    if (idleOnce) {
      idleOnce = false;
      return send(200, { sessionId: null, status: null, scheduledAt: null, canPostpone: false });
    }
    return send(200, {
      sessionId: session.id,
      status: session.status,
      scheduledAt: new Date().toISOString(),
      canPostpone: false,
    });
  }

  const m = pathname.match(/^\/api\/elder\/sessions\/([^/]+)\/(start|answers|end)$/);
  if (req.method !== 'POST' || !m) return fail(404, 'NOT_FOUND');
  const [, id, action] = m;
  if (id !== session.id) return fail(409, 'SESSION_ENDED');
  const ended = session.status === 'COMPLETED' || session.status === 'PARTIAL';

  // 통화 시작
  if (action === 'start') {
    if (ended) return fail(409, 'SESSION_ENDED');
    session.status = 'IN_PROGRESS';
    await sleep(1500); // '잠시만요' 화면이 보이게
    return send(200, { totalQuestions: QUESTIONS.length, question: question(1) });
  }

  // 대답 제출
  if (action === 'answers') {
    if (ended) return fail(409, 'SESSION_ENDED');
    const form = await readText(req);
    const no = Number(field(form, 'questionNo'));
    const attempt = Number(field(form, 'attempt'));
    console.log(`  대답 questionNo=${no} attempt=${attempt} (요청 ${form.length}바이트)`);
    await sleep(1200); // '확인하고 있어요' 화면이 보이게

    if (DANGER && no === 1) {
      session.status = 'PARTIAL';
      return send(200, { next: 'END', notice: notice(DANGER_TEXT), question: null });
    }
    if (no === 2 && attempt === 1) {
      return send(200, { next: 'RETRY', notice: notice(RETRY_TEXT), question: question(2) });
    }
    if (no === 3 && !session.failedOnce) {
      session.failedOnce = true;
      return fail(503, 'TRY_AGAIN'); // 앱이 같은 녹음으로 한 번 다시 보내는지 확인
    }
    session.answered.add(no);
    if (no >= QUESTIONS.length) return send(200, { next: 'END', notice: null, question: null });
    return send(200, { next: 'QUESTION', notice: null, question: question(no + 1) });
  }

  // 대화 종료
  if (ended) return fail(409, 'SESSION_ENDED');
  session.status = 'COMPLETED';
  send(200, { status: 'COMPLETED', answeredCount: session.answered.size });
  session = newSession();
  idleOnce = true;
}).listen(PORT, () => {
  console.log(`통화 목 서버: http://localhost:${PORT}${DANGER ? ' (DANGER=1: 위험 종료)' : ''}`);
});

function readText(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    req.on('end', () => resolve(Buffer.concat(chunks).toString('latin1')));
    req.on('error', reject);
  });
}

/** multipart 본문에서 글자 칸 하나를 꺼낸다 (목 서버용 간단 파서) */
function field(form, name) {
  return form.match(new RegExp(`name="${name}"\\r\\n\\r\\n([^\\r]*)`))?.[1];
}

// 레포에 음성 파일을 두지 않으려고 신호음(띵동, 0.6초)을 코드로 만든다 (poc/one-turn과 같은 방식)
function beepWav(rate = 16000) {
  const samples = [];
  for (const [freq, sec] of [
    [660, 0.25],
    [0, 0.1],
    [880, 0.25],
  ]) {
    const n = Math.round(rate * sec);
    const fade = rate * 0.01;
    for (let i = 0; i < n; i++) {
      const envelope = Math.min(1, i / fade, (n - i) / fade);
      samples.push(freq ? Math.sin((2 * Math.PI * freq * i) / rate) * envelope * 0.3 : 0);
    }
  }
  const wav = Buffer.alloc(44 + samples.length * 2);
  wav.write('RIFF', 0);
  wav.writeUInt32LE(36 + samples.length * 2, 4);
  wav.write('WAVEfmt ', 8);
  wav.writeUInt32LE(16, 16);
  wav.writeUInt16LE(1, 20); // PCM
  wav.writeUInt16LE(1, 22); // mono
  wav.writeUInt32LE(rate, 24);
  wav.writeUInt32LE(rate * 2, 28);
  wav.writeUInt16LE(2, 32);
  wav.writeUInt16LE(16, 34);
  wav.write('data', 36);
  wav.writeUInt32LE(samples.length * 2, 40);
  samples.forEach((s, i) => wav.writeInt16LE(Math.round(s * 32767), 44 + i * 2));
  return wav;
}
