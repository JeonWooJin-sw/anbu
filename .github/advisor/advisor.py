#!/usr/bin/env python3
"""안부 PR 도우미.

  python advisor.py guard   → 다른 사람 코드를 깨뜨리는 변경만 검사한다. 걸리면 실패(머지 막음).
  python advisor.py advise  → 기획서 기준 추천을 PR 댓글 하나로 단다. 항상 성공(머지 안 막음).

로컬 시험:  python advisor.py advise --fixture fixture.json [--print]
규칙은 .github/advisor-rules.yml에 있다.
"""
import fnmatch
import json
import os
import re
import sys
import urllib.request

import yaml

MARKER = "<!-- anbu-advisor -->"
ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
RULES_PATH = os.path.join(ROOT, ".github", "advisor-rules.yml")


# ───────────────────────── GitHub 접근 ─────────────────────────
def gh(path, method="GET", data=None):
    req = urllib.request.Request(
        "https://api.github.com" + path,
        method=method,
        data=json.dumps(data).encode() if data is not None else None,
        headers={
            "Authorization": "Bearer " + os.environ["GITHUB_TOKEN"],
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
        },
    )
    with urllib.request.urlopen(req) as r:
        body = r.read()
        return json.loads(body) if body else None


def load_context(fixture):
    if fixture:
        with open(fixture, encoding="utf-8") as f:
            d = json.load(f)
        return d["repo"], d["pr"], d["files"]
    with open(os.environ["GITHUB_EVENT_PATH"], encoding="utf-8") as f:
        event = json.load(f)
    repo = os.environ["GITHUB_REPOSITORY"]
    pr = event["pull_request"]
    files, page = [], 1
    while True:
        batch = gh(f"/repos/{repo}/pulls/{pr['number']}/files?per_page=100&page={page}")
        files += batch
        if len(batch) < 100 or page >= 30:
            break
        page += 1
    return repo, pr, files


# ───────────────────────── 도우미 함수 ─────────────────────────
def match(path, patterns):
    return any(fnmatch.fnmatch(path, p) for p in patterns or [])


def added_lines(f):
    """patch에서 추가된 줄과 새 파일 기준 줄 번호를 돌려준다."""
    out, line = [], 0
    for raw in (f.get("patch") or "").splitlines():
        m = re.match(r"^@@ -\d+(?:,\d+)? \+(\d+)(?:,\d+)? @@", raw)
        if m:
            line = int(m.group(1))
            continue
        if raw.startswith("+") and not raw.startswith("+++"):
            out.append((line, raw[1:]))
            line += 1
        elif raw.startswith("-"):
            continue
        else:
            line += 1
    return out


def sections(body):
    """PR 본문을 '## 제목' 단위로 나누고 HTML 주석을 지운다."""
    body = re.sub(r"<!--.*?-->", "", body or "", flags=re.S)
    parts, cur = {}, None
    for ln in body.splitlines():
        if ln.strip() == "---":  # 템플릿 아래 체크리스트는 어느 칸에도 넣지 않는다
            cur = None
            continue
        m = re.match(r"^##\s+(.+?)\s*$", ln)
        if m:
            cur = m.group(1).strip()
            parts[cur] = []
        elif cur:
            parts[cur].append(ln)
    return {k: "\n".join(v).strip() for k, v in parts.items()}


def codeowners():
    path = os.path.join(ROOT, ".github", "CODEOWNERS")
    rules = []
    if not os.path.exists(path):
        return rules
    for ln in open(path, encoding="utf-8"):
        ln = ln.strip()
        if not ln or ln.startswith("#"):
            continue
        pat, *owners = ln.split()
        owners = [o.lstrip("@").lower() for o in owners if o.startswith("@")]
        if owners:
            rules.append((pat, owners))
    return rules


def owners_of(path, rules):
    found = None
    for pat, owners in rules:  # 아래쪽 줄이 우선
        p = pat.lstrip("/")
        if p.endswith("/"):
            hit = path.startswith(p)
        elif p == "*":
            hit = True
        else:
            hit = fnmatch.fnmatch(path, p) or path.startswith(p.rstrip("*"))
        if hit:
            found = owners
    return found


# ───────────────────────── guard (막음) ─────────────────────────
def run_guard(cfg, pr, files):
    g, errors = cfg["guard"], []
    head = pr["head"]["ref"]
    names = [f["filename"] for f in files]

    changed_contract = [n for n in names if match(n, g["contract"]["paths"])]
    if changed_contract and not head.startswith(g["contract"]["branch_prefix"]):
        errors.append((changed_contract[0],
            f"공용 계약은 `{g['contract']['branch_prefix']}` 브랜치에서만 바꿔요. 계약 변경을 따로 PR로 올려 주세요 (CONTRIBUTING 4절)."))

    changed_gen = [n for n in names if match(n, g["generated"]["paths"])]
    if changed_gen and not changed_contract:
        errors.append((changed_gen[0],
            "생성된 파일만 바뀌었어요. 생성 파일은 직접 고치지 말고 계약을 바꾼 뒤 다시 생성해 주세요."))

    for f in files:
        n = f["filename"]
        if f["status"] in ("added", "renamed") and match(n, g["migration"]["paths"]):
            if not re.match(g["migration"]["name_pattern"], os.path.basename(n)):
                errors.append((n, "Flyway 파일 이름은 V{YYYYMMDD}_{순번}__{설명}.sql 형식이에요 (예: V20261028_1__create_calls.sql)."))
        if f["status"] != "removed" and match(n, g["forbidden_files"]["paths"]) and not match(n, g["forbidden_files"]["allow"]):
            errors.append((n, "비밀값이 들어가는 파일은 커밋하지 않아요. 키 이름만 .env.example에 적어 주세요."))
        for ln, text in added_lines(f):
            for sp in g["secret_patterns"]:
                if re.search(sp["regex"], text):
                    errors.append((n, f"{sp['name']}로 보이는 값이 있어요 ({ln}번째 줄). 값은 지우고 환경 변수로 넣어 주세요.", ln))

    # 같은 Flyway 버전 번호가 두 개 이상이면 막는다 (체크아웃된 전체 기준)
    seen = {}
    for dp, _, fs in os.walk(os.path.join(ROOT, "backend")):
        if "db/migration" not in dp.replace("\\", "/"):
            continue
        for fn in fs:
            m = re.match(r"^V([\d_]+?)__", fn)
            if m:
                seen.setdefault(m.group(1), []).append(fn)
    for ver, fns in seen.items():
        if len(fns) > 1:
            errors.append(("backend", f"Flyway 버전 V{ver}가 겹쳐요: {', '.join(fns)}. 순번을 바꿔 주세요."))

    for e in errors:
        loc = f"file={e[0]}" + (f",line={e[2]}" if len(e) > 2 else "")
        print(f"::error {loc}::{e[1]}")
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as s:
            s.write("### 🛑 막음 검사\n\n" + ("\n".join(f"- `{e[0]}` — {e[1]}" for e in errors) if errors else "✅ 통과") + "\n")
    print(f"guard: {len(errors)}건")
    return 1 if errors else 0


# ───────────────────────── advise (추천) ─────────────────────────
def run_advise(cfg, repo, pr, files):
    items = []
    names = [f["filename"] for f in files]
    head, author = pr["head"]["ref"], (pr.get("user") or {}).get("login", "").lower()

    # 파일·줄 규칙
    for r in cfg.get("advise", []):
        hits = []
        for f in files:
            n = f["filename"]
            if f["status"] == "removed" or not match(n, r["paths"]) or match(n, r.get("exclude")):
                continue
            if r.get("on_status") and f["status"] not in r["on_status"]:
                continue
            if r.get("added_line"):
                for ln, text in added_lines(f):
                    if re.search(r["added_line"], text):
                        hits.append(f"`{n}` {ln}번째 줄")
                        break
            else:
                hits.append(f"`{n}`")
        if hits:
            items.append((r["title"], r["message"].strip(), r.get("ref", ""), hits))

    # PR 단위 규칙
    size = sum(f.get("additions", 0) + f.get("deletions", 0) for f in files if not match(f["filename"], cfg.get("size_exclude")))
    if size > cfg.get("size_limit", 400):
        items.append(("PR이 조금 커요",
            f"생성 파일·문서를 빼고 {size}줄이 바뀌었어요(권장 {cfg['size_limit']}줄). 나눌 수 있으면 리뷰가 빨라지고 충돌도 줄어요.",
            "CONTRIBUTING 3절", []))

    if cfg.get("branch_pattern") and not re.match(cfg["branch_pattern"], head):
        items.append(("브랜치 이름 형식이 달라요",
            f"`{head}` → `<종류>/<이슈번호>-<설명>` 형식(예: `feat/12-elder-pairing`)이면 대시보드와 이슈가 자동으로 연결돼요.",
            "CONTRIBUTING 1절", []))

    sec = sections(pr.get("body"))
    empty = [s for s in cfg.get("template_sections", []) if not re.sub(r"[-*\s]", "", sec.get(s, ""))]
    if "연결점" in sec and "[x]" not in sec["연결점"].lower():
        empty.append("연결점(체크 없음)")
    if empty:
        items.append(("PR 템플릿 칸이 비어 있어요",
            "비어 있는 칸: " + ", ".join(empty) + ". 이 칸들이 그대로 개발 기록 대시보드가 되고, 다음 사람이 이어받는 근거가 돼요. 해당 없으면 \"없음\"이라고만 적어 주세요.",
            "CONTRIBUTING 3절", []))

    # 목표 항목 ID가 dashboard/goals.js에 있는지
    goal_text = sec.get("목표 항목", "")
    if re.sub(r"[-*\s]", "", goal_text) and goal_text.strip() not in ("없음", "- 없음"):
        try:
            known = set(re.findall(r'id:\s*"([GF]\d{2})"', open(os.path.join(ROOT, "dashboard", "goals.js"), encoding="utf-8").read()))
        except FileNotFoundError:
            known = set()
        used = re.findall(r"\b([GF]\d{2})\b", goal_text)
        unknown = sorted(set(u for u in used if known and u not in known))
        if unknown:
            items.append(("목표 항목 ID를 찾지 못했어요",
                f"{', '.join(unknown)} 은(는) dashboard/goals.js에 없어요. 오타인지 확인하거나, 새 목표라면 goals.js를 고치는 PR을 같이 올려 주세요.",
                "dashboard/README.md", []))
        elif not used:
            items.append(("목표 항목을 ID로 적어 주세요",
                "대시보드는 `G04 완료`처럼 목표 ID와 상태를 읽어요. 해당 목표가 없으면 \"없음\"이라고 적어 주세요.",
                "dashboard/README.md", []))

    fn = cfg.get("feature_note", {})
    if fn and head.startswith(fn["branch_prefix"]):
        linked = fn["path"] in (pr.get("body") or "") or any(n.startswith(fn["path"]) for n in names)
        if not linked:
            items.append(("기능 노트가 연결되지 않았어요",
                f"새 기능이면 `{fn['path']}`에 한 장짜리 기능 노트를 쓰고 PR 본문에 링크해 주세요. 어떻게 만들지는 맡은 사람이 정하고, 연결되는 사람이 리뷰하는 방식이에요.",
                "docs/features/README.md", []))

    owners = codeowners()
    if owners and author:
        others = {}
        for n in names:
            o = owners_of(n, owners)
            if o and author not in o:
                others.setdefault(", ".join("@" + x for x in o), []).append(f"`{n}`")
        for who, fs in others.items():
            items.append(("다른 담당 폴더를 고쳤어요",
                f"{who} 님 담당 폴더예요. 리뷰 요청이 자동으로 갔어요. 상대 쪽 동작이 바뀌는 변경이면 PR에 한 줄 설명을 남겨 주세요.",
                ".github/CODEOWNERS", fs))

    # 댓글 만들기
    lines = [MARKER, "### 💡 PR 도우미",
             "기획서 기준 **추천**이에요. 머지를 막지 않아요. 다르게 가는 게 맞다면 PR의 **기획서와 다른 점**에 이유만 적어 주세요.",
             "규칙이 이상하면 `.github/advisor-rules.yml`을 고치는 PR을 올려 주세요.", ""]
    if not items:
        lines.append("✅ 추천할 내용이 없어요.")
    for i, (title, msg, ref, hits) in enumerate(items[:15], 1):
        lines.append(f"**{i}. {title}**" + (f" — {', '.join(hits[:5])}" + (" 외" if len(hits) > 5 else "") if hits else ""))
        lines.append(f"> {msg}")
        if ref:
            lines.append(f"> 근거: {ref}")
        lines.append("")
    if len(items) > 15:
        lines.append(f"…외 {len(items) - 15}건이 더 있어요. 큰 PR을 나누면 하나씩 보기 쉬워요.")
    body = "\n".join(lines)
    return body, len(items)


def post_comment(repo, number, body):
    comments = gh(f"/repos/{repo}/issues/{number}/comments?per_page=100") or []
    mine = [c for c in comments if MARKER in (c.get("body") or "")]
    if mine:
        gh(f"/repos/{repo}/issues/comments/{mine[-1]['id']}", "PATCH", {"body": body})
    else:
        gh(f"/repos/{repo}/issues/{number}/comments", "POST", {"body": body})


def main():
    mode = sys.argv[1] if len(sys.argv) > 1 else "advise"
    fixture = sys.argv[sys.argv.index("--fixture") + 1] if "--fixture" in sys.argv else None
    with open(RULES_PATH, encoding="utf-8") as f:
        cfg = yaml.safe_load(f)
    repo, pr, files = load_context(fixture)
    if mode == "guard":
        sys.exit(run_guard(cfg, pr, files))
    body, n = run_advise(cfg, repo, pr, files)
    print(f"advise: {n}건")
    if fixture or "--print" in sys.argv:
        print(body)
    else:
        try:
            post_comment(repo, pr["number"], body)
        except Exception as e:  # 추천은 실패해도 머지를 막지 않는다
            print(f"::warning::댓글을 달지 못했어요: {e}")
    sys.exit(0)


if __name__ == "__main__":
    main()
