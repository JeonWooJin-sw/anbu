# 공용 UI — 담당 A (프론트엔드 · 모희주)

고령자 PWA(`apps/elder-pwa`)와 보호자 PWA(`apps/guardian-pwa`)가 **실제로 같이 쓰는 컴포넌트만** 넣는다. 예: 글자 크기·색 토큰, 큰 버튼, 판정 상태 표시.
한쪽 앱에서만 쓰는 컴포넌트는 그 앱 폴더에 둔다.

수치는 화면 목업(anbu-screens.html, v2)을 그대로 따른다.

## 들어 있는 것

| 이름 | 파일 | 쓰는 법 |
| --- | --- | --- |
| 토큰 | `src/tokens.css` | 앱 진입점에서 `import '@anbu/ui/tokens.css'` 한 번 |
| `Button` · `ButtonLink` | `src/Button.tsx` | `<Button size="lg" icon={<Icon name="check" size={32} />}>다 말했어요</Button>` |
| `Icon` | `src/Icon.tsx` · `src/icon-paths.ts` | `<Icon name="phone-fill" size={32} />` — 색은 글자색을 따른다 |

### Button

| `size` | 쓰는 곳 | 높이 · 둥글기 · 글자 |
| --- | --- | --- |
| `lg` | 고령자 앱 | 90 · 22 · 28px |
| `md` (기본) | 보호자 앱 | 56 · 16 · 17px |

| `variant` | 모양 | 예 |
| --- | --- | --- |
| `primary` (기본) | 초록 | 받기, 로그인, 저장 |
| `secondary` | 회색 | 다시 확인, 지금 보내기 |
| `danger` | 빨강 | 지우기 |
| `danger-secondary` | 회색 바탕 · 빨간 글자 | 삭제 |
| `ghost` | 글자만 | 나중에 연결할게요 |

- 기본은 가로를 꽉 채운다. 두 버튼을 나란히 둘 때는 `block={false}`.
- 전화 걸기처럼 링크가 필요하면 `ButtonLink`(`href` 필수)를 쓴다.

### Icon

목업에 쓰인 Phosphor 아이콘 45개 (MIT, Copyright (c) 2023 Phosphor Icons — 저작권 문구는 `icon-paths.ts` 첫 줄). 이름은 Phosphor 이름에서 `ph-`를 뺀 것이다.
목업에 없는 아이콘이 필요하면 [phosphoricons.com](https://phosphoricons.com)에서 같은 이름의 경로를 `icon-paths.ts`에 추가한다.
