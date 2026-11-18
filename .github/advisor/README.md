# PR 도우미

PR이 열리거나 바뀔 때 두 가지를 실행한다.

| 작업 | 하는 일 | 걸리면 |
| --- | --- | --- |
| `guard` | 다른 사람 코드를 깨뜨리는 변경 검사: 계약을 `contract/` 밖에서 변경, 생성 파일만 수정, Flyway 이름·번호 겹침, `.env`·키 파일, 비밀값 | **머지 막힘** (main 보호의 필수 검사) |
| `advise` | 기획·설계·명세 기준 추천: 목표 항목 ID 확인, 상태값 문자열, API 주소 직접 사용, 프롬프트·위험 표현을 코드에 넣음, 대화 로그, 현재 시각 직접 호출, 녹음 파일, PR 크기·템플릿·브랜치 이름, 다른 담당 폴더 | PR 댓글 하나 (계속 갱신). **머지는 그대로 가능** |

## 규칙 고치기

- 규칙은 [`../advisor-rules.yml`](../advisor-rules.yml)에 있다. 코드를 몰라도 고칠 수 있다.
- 규칙이 틀렸거나 너무 시끄러우면 그 파일을 고치는 PR을 올린다.
- 새 규칙에는 `message`(왜 필요한지)와 `ref`(문서 근거 `docs/01~04`)를 꼭 넣는다.
- `guard`에 넣는 것은 신중하게 정한다. **다른 사람 코드가 실제로 깨지는 것만** 넣는다.

## 로컬에서 시험하기

```bash
pip install pyyaml
python .github/advisor/advisor.py advise --fixture my-pr.json
python .github/advisor/advisor.py guard  --fixture my-pr.json
```

`my-pr.json`은 아래 모양이다. GitHub API의 PR 파일 목록과 같다.

```json
{"repo": "owner/anbu",
 "pr": {"number": 1, "body": "## 연결점 ...", "head": {"ref": "feat/12-x"}, "user": {"login": "me"}},
 "files": [{"filename": "apps/elder-pwa/src/a.ts", "status": "added", "additions": 3, "deletions": 0,
            "patch": "@@ -0,0 +1,1 @@\n+const s = \"COMPLETED\""}]}
```
