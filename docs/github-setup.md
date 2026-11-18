# GitHub 레포 설정 체크리스트 (관리자용)

한 번만 하면 된다. 순서대로 진행한다.

## 0. 먼저 정할 것

GitHub 요금제상, **비공개 레포에서 브랜치 보호·필수 리뷰어·CODEOWNERS는 Pro 또는 Team 플랜**에서만 된다. 무료 개인 계정과 무료 조직 계정에서는 안 된다.

| 방법 | 판단 |
| --- | --- |
| 레포 주인의 개인 계정(Pro) + 비공개 | **추천.** 학생 개발자 팩(GitHub Education)으로 Pro를 무료로 받을 수 있다 |
| 공개 레포 | 무료로 다 되지만 기획서와 기록이 외부에 공개된다 |
| 무료 조직 계정 + 비공개 | 브랜치 보호가 안 돼서 비추천 |

GitHub Pages에 올리면 레포가 비공개여도 사이트 자체는 공개된다. 그래서 대시보드는 당분간 로컬에서 연다.

## 1. 레포 만들기와 첫 push

GitHub에서 빈 레포 `anbu`를 만든다. README, .gitignore 추가 옵션은 끈다. 그다음 이 폴더에서 실행한다.

```bash
cd anbu
git init -b main
git add .
git commit -m "chore: 기획 문서와 레포 뼈대"
git remote add origin https://github.com/<주인아이디>/anbu.git
git push -u origin main
```

> **2 · 4 · 5 · 6절은 `scripts/setup-github.sh`로 설정할 수 있다.** 3절(main 보호)은 팀원 첫 PR 뒤에 손으로 건다.

## 2. Settings → General

- Features: **Wiki 끄기**, **Discussions 끄기**. 문서는 `docs/` 한 곳에만 둔다.
- Pull Requests:
  - **Allow squash merging**만 켠다. Merge commit과 Rebase merging은 끈다.
  - Default commit message는 **Pull request title**로 둔다.
  - **Automatically delete head branches**를 켠다.

## 3. Settings → Branches (또는 Rules → Rulesets), 대상 `main`

- [x] Require a pull request before merging
  - Required approvals: **1**
  - [x] Dismiss stale pull request approvals when new commits are pushed
  - [x] Require review from Code Owners
- [x] Block force pushes
- [x] Require status checks to pass: **`guard`** 하나만 선택한다. 목록에 안 보이면 PR을 한 번 올려서 PR 도우미가 돈 뒤에 선택한다.
  - `advise`는 **선택하지 않는다.** 추천만 하고 막지 않는 작업이다.
  - 코드 뼈대와 CI(빌드·테스트)가 생기면 그 작업도 여기에 추가한다.

## 3-1. Settings → Actions → General

- Actions permissions: **Allow all actions** (또는 GitHub 공식 액션 허용)
- Workflow permissions: 기본값(읽기)으로 둬도 된다. 각 워크플로가 필요한 권한을 파일 안에서 직접 요청한다.
  - PR 도우미(`pr-helper.yml`): PR 댓글
  - 개발 현황 대시보드(`dashboard.yml`): `dashboard-data` 브랜치에 기록 올리기
- **`dashboard-data` 브랜치는 보호하지 않는다.** 대시보드 기록만 올라가는 자동 브랜치다. main 보호 규칙은 main에만 건다.
- 첫 PR이 머지된 뒤 Actions 탭에서 "개발 기록 대시보드"가 돌았는지 확인한다. 바로 보고 싶으면 그 워크플로의 **Run workflow**를 누른다.

## 4. Issues → Labels

기본 라벨은 지워도 된다.

| 라벨 | 색 | 용도 |
| --- | --- | --- |
| 기록 | `#6366F1` | 대시보드에 모일 기록 |
| 막힘 | `#EF4444` | 반나절 이상 막힘 |
| 결정 | `#8B5CF6` | 계약·범위·규칙 결정 |
| 통합 | `#10B981` | 금요일 통합 세션 |
| 검증 | `#0EA5E9` | P-06 같은 검증 |
| elder | `#059669` | 어르신 앱 |
| guardian | `#2563EB` | 보호자 앱 |
| be-call | `#7C3AED` | 백엔드 AI·대화 |
| be-data | `#D97706` | 백엔드 데이터·일정 |
| infra | `#64748B` | compose·CI·AWS |
| contracts | `#DB2777` | 공용 계약 |

> 이슈 템플릿이 붙이는 라벨(기록·막힘·결정)이 레포에 없으면 붙지 않는다. 먼저 만들어 둔다.

## 5. Issues → Milestones

| 이름 | 마감 |
| --- | --- |
| M1 1주차: 정상 흐름 구현·배포 · 측정 대상 기능 동결 | 11/25 |
| M2 2주차: 테스트 환경 구성 · 팀 내부 사용 | 12/2 |
| M3 3주차: 사용자 테스트 · 부가 기능 | 12/9 |
| M4 4주차: 장애 전환 · KPI 집계 · 리허설 · 발표 | 12/16 (12/17 발표) |

주차와 기간은 [04-execution-plan.md §3.2](04-execution-plan.md#32-주차별-일정과-완료-기준)를 따른다. 이전 이름(M1~M5)으로 이미 만든 마일스톤은 스크립트가 지우지 않으므로, GitHub에서 닫거나 지운다.

## 6. 초대

Settings → Collaborators → Add people로 3명을 초대한다. 초대받은 사람은 메일이나 GitHub 알림에서 수락해야 한다.

## 7. 첫 PR (팀원 각자)

각자 아래 순서로 PR 한 번을 끝까지 해 본다. 브랜치는 `chore/<이슈번호>-add-<아이디>`처럼 만든다.

1. `README.md` 역할표에 자기 GitHub 아이디를 넣는다.
2. `.github/CODEOWNERS`에서 자기 담당 경로의 `#`을 지우고 아이디를 넣는다(프론트엔드 A · 인프라 B · 백엔드 BE-A/BE-B).
3. `dashboard/team.json`의 자기 역할 칸에 아이디를 넣는다.
4. PR 템플릿을 채워서 올린다. 목표 항목은 "없음", 연결점은 "해당 없음"에 체크한다.
5. 다른 사람이 승인하면 squash 머지한다.

팀원 등록이 끝나면 CODEOWNERS가 동작하기 시작한다. 이후 [docs/README.md 미결 표](README.md#미결-사항)를 기준으로 구현 전 미결 사항을 확정한다.
