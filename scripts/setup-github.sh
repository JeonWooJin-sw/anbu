#!/usr/bin/env bash
# 안부 레포 GitHub 초기 설정 — 레포 주인이 한 번 실행한다. (docs/github-setup.md 2 · 4 · 5 · 6절)
#
#   bash scripts/setup-github.sh                       설정 · 라벨 · 마일스톤
#   bash scripts/setup-github.sh 아이디1 아이디2 아이디3   + 팀원 초대 (쓰기 권한)
#
# 필요한 것: GitHub CLI(gh) 로그인 상태 (gh auth status). 여러 번 실행해도 안전하다.
# main 보호 규칙(3절)은 팀원 첫 PR 뒤에 웹에서 직접 건다.
set -euo pipefail

command -v gh >/dev/null || { echo "gh가 없습니다: brew install gh 후 gh auth login"; exit 1; }
gh auth status >/dev/null 2>&1 || { echo "gh 로그인이 필요합니다: gh auth login"; exit 1; }

REPO=$(gh repo view --json nameWithOwner -q .nameWithOwner)
echo "▶ 대상 레포: $REPO"

echo "▶ 1/4 머지 방식 · 기능 (squash만, 머지 후 브랜치 자동 삭제, Wiki 끄기)"
gh api -X PATCH "repos/$REPO" --silent \
  -F allow_squash_merge=true -F allow_merge_commit=false -F allow_rebase_merge=false \
  -F delete_branch_on_merge=true -F has_wiki=false \
  -f squash_merge_commit_title=PR_TITLE -f squash_merge_commit_message=BLANK \
  -f description="안부 — 고령자 음성 안부 확인 서비스 (클라우드 프로젝트)"

echo "▶ 2/4 라벨"
label() { gh label create "$1" --color "$2" --description "$3" --force -R "$REPO" >/dev/null && echo "   · $1"; }
label "기록"      6366F1 "대시보드에 모일 기록"
label "막힘"      EF4444 "반나절 이상 막힘"
label "결정"      8B5CF6 "계약 · 범위 · 규칙 결정"
label "통합"      10B981 "통합 세션"
label "검증"      0EA5E9 "PoC · 측정 · 실기기 검증"
label "elder"     059669 "어르신 앱"
label "guardian"  2563EB "보호자 앱"
label "be-call"   7C3AED "백엔드 AI · 대화"
label "be-data"   D97706 "백엔드 데이터 · 일정"
label "infra"     64748B "compose · CI · AWS"
label "contracts" DB2777 "공용 계약"

echo "▶ 3/4 마일스톤"
EXISTING=$(gh api "repos/$REPO/milestones?state=all&per_page=100" -q '.[].title')
milestone() {
  if printf '%s\n' "$EXISTING" | grep -qxF "$1"; then echo "   · $1 (이미 있음)"
  else gh api "repos/$REPO/milestones" --silent -f title="$1" -f due_on="$2" && echo "   · $1"; fi
}
milestone "M1 PoC · 한 턴 준비"         "2026-11-01T14:59:59Z"
milestone "M2 한 턴 왕복 · 설정 · 푸시"   "2026-11-04T14:59:59Z"
milestone "M3 3~4턴 · 요약 · AWS"       "2026-11-08T14:59:59Z"
milestone "M4 중간 발표"               "2026-11-12T14:59:59Z"
milestone "M5 최종 발표"               "2026-12-17T14:59:59Z"

echo "▶ 4/4 팀원 초대"
if [ "$#" -eq 0 ]; then
  echo "   · 건너뜀 (아이디를 붙여 다시 실행: bash scripts/setup-github.sh 아이디1 아이디2 아이디3)"
else
  for u in "$@"; do
    u="${u#@}"
    gh api -X PUT "repos/$REPO/collaborators/$u" --silent -f permission=push && echo "   · $u 초대 보냄 (메일 · 알림에서 수락해야 함)"
  done
fi

echo
echo "▶ 확인"
PLAN=$(gh api user -q .plan.name 2>/dev/null || echo "?")
echo "   · 요금제: $PLAN  (pro가 아니면 비공개 레포에 main 보호 규칙을 걸 수 없다 → 학생 개발자 팩)"
echo "   · 최근 Actions:"
gh run list -R "$REPO" --limit 3 2>/dev/null | sed 's/^/     /' || true
echo
echo "남은 일: 팀원 첫 PR(아이디 등록)이 끝나면 docs/github-setup.md 3절대로 main 보호 규칙을 건다."
