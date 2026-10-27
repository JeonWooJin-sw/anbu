#!/usr/bin/env node
// 최신 개발 기록을 받아 dashboard/data.local.js로 저장하고 대시보드를 연다.
//   node scripts/dashboard.mjs            받고 열기
//   node scripts/dashboard.mjs --no-open  받기만
// data.local.js는 .gitignore에 있어 커밋되지 않는다.
import { execSync } from "node:child_process";
import { writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
try {
  execSync("git fetch origin dashboard-data", { cwd: root, stdio: "inherit" });
} catch {
  console.error("dashboard-data 브랜치를 받지 못했어요. 아직 첫 기록이 만들어지지 않았거나(main에 PR이 한 번 머지되어야 해요) 원격 연결을 확인해 주세요.");
  process.exit(1);
}
const data = execSync("git show origin/dashboard-data:data.js", { cwd: root }).toString("utf8");
writeFileSync(join(root, "dashboard", "data.local.js"), data, "utf8");
console.log("최신 기록을 받았어요 → dashboard/data.local.js");

const page = join(root, "dashboard", "index.html");
if (!process.argv.includes("--no-open")) {
  const cmd = process.platform === "darwin" ? "open" : process.platform === "win32" ? 'start ""' : "xdg-open";
  try { execSync(`${cmd} "${page}"`, { stdio: "ignore", shell: true }); }
  catch { console.log("브라우저로 직접 열어 주세요: " + page); }
}
