// 계약(packages/contracts)에서 이 앱이 쓸 API 타입과 공용 상수를 만든다.
// 실행: pnpm gen:api  (루트에서 실행하면 두 앱 모두 만든다)
// 만든 파일(src/api/schema.d.ts, src/api/enums.ts)은 직접 고치지 않는다.
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import openapiTS, { astToString } from 'openapi-typescript';

const contracts = new URL('../../../packages/contracts/', import.meta.url);
const outDir = new URL('../src/api/', import.meta.url);
const HEADER = '// 자동 생성 파일 — 직접 고치지 마세요. `pnpm gen:api`로 다시 만듭니다.\n';

mkdirSync(outDir, { recursive: true });

// 1) API 요청·응답 타입
const ast = await openapiTS(new URL('openapi.yaml', contracts));
writeFileSync(
  new URL('schema.d.ts', outDir),
  `${HEADER}// 원본: packages/contracts/openapi.yaml\n\n${astToString(ast)}`,
);

// 2) 공용 상수 — 상태·판정 값은 문자열을 직접 쓰지 않고 이 상수를 쓴다 (AGENTS.md)
const { $defs } = JSON.parse(
  readFileSync(new URL('schemas/common-enums.schema.json', contracts), 'utf8'),
);
let enums = `${HEADER}// 원본: packages/contracts/schemas/common-enums.schema.json\n`;
for (const [name, def] of Object.entries($defs)) {
  const members = def.enum.map((v) => `  ${v}: '${v}',`).join('\n');
  enums += `\n/** ${def.description} */\nexport const ${name} = {\n${members}\n} as const;\n`;
  enums += `export type ${name} = (typeof ${name})[keyof typeof ${name}];\n`;
}
writeFileSync(new URL('enums.ts', outDir), enums);

console.log(`gen:api → ${new URL('.', outDir).pathname} (schema.d.ts, enums.ts)`);
