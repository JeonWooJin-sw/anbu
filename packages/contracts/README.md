# 공용 계약 — 담당 전원

- `openapi.yaml`: 모든 API의 계약([docs/03-spec.md](../../docs/03-spec.md) 16종). 앱의 TypeScript 타입은 여기서 자동 생성한다(직접 수정 금지).
- `schemas/`: 공용 열거값([common-enums.schema.json](schemas/common-enums.schema.json)) 및 LLM 출력·메시지 JSON Schema

**변경 규칙**
- `contract/` 브랜치로만 바꾼다.
- 프론트 1명과 백엔드 1명 이상이 승인해야 머지한다.
- 올리면 단톡에 알린다.

> 기준 문서: [docs/03-spec.md §1.3~§1.4, §3~§8](../../docs/03-spec.md) (API 16종 및 공용 열거값)
