# 스크립트 — 담당 B (전우진)

| 스크립트 | 하는 일 |
| --- | --- |
| `dashboard.mjs` | 최신 개발 기록(`dashboard-data` 브랜치)을 받아 `dashboard/data.local.js`로 저장하고 대시보드를 연다 |
| `setup-github.sh` | 레포 주인용 1회 설정: squash 머지 · 라벨 · 마일스톤 · 팀원 초대 (`gh` 로그인 필요) |

이후 AWS 축소·이중화 배포, 상태 확인, 운영 자동화 스크립트를 [02-design.md §4](../docs/02-design.md#4-인프라-아키텍처)에 맞춰 추가한다.
