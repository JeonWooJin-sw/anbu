# 스크립트 — 담당 B

| 스크립트 | 하는 일 |
| --- | --- |
| `dashboard.mjs` | 최신 개발 기록(`dashboard-data` 브랜치)을 받아 `dashboard/data.local.js`로 저장하고 대시보드를 연다 |
| `setup-github.sh` | 레포 주인용 1회 설정: squash 머지 · 라벨 · 마일스톤 · 팀원 초대 (`gh` 로그인 필요) |

이후 v4 2.5의 명령 계약(local, deploy, smoke, pause, resume, backup, rollback, cleanup)을 11/2 ~ 8 실배포에 맞춰 추가한다. P-06은 런북의 콘솔·기본 CLI로 진행한다.
