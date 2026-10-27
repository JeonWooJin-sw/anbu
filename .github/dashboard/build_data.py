#!/usr/bin/env python3
"""안부 개발 기록 생성기 — 머지된 PR · 기록 이슈를 읽어 dashboard/data.js 형식으로 만든다.

  python .github/dashboard/build_data.py --out data.js                 (GitHub Actions)
  python .github/dashboard/build_data.py --fixture f.json --out x.js   (로컬 시험)

읽는 것 (PR · 이슈 템플릿의 칸):
  ## 목표 항목      → "G04 완료", "G09: 막힘" 처럼 목표 ID와 상태
  ## 연결점         → 체크한 번호, "단계 변화: 8: ◐ → ●"
  ## 한 일 / ## 다음 사람에게(@아이디) / ## 확인 방법 · 증거 / ## 기획서와 다른 점
사람 ↔ 역할 연결은 dashboard/team.json.
"""
import datetime as dt
import json
import os
import re
import sys
import urllib.request

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
KST = dt.timezone(dt.timedelta(hours=9))
GOAL_RE = re.compile(r"\b([GF]\d{2})\b")
STATUS_WORDS = [("시작 전", "todo"), ("진행 중", "doing"), ("진행", "doing"), ("완료", "done"), ("막힘", "blocked")]
LV = {"○": 0, "◐": 1, "●": 2, "★": 3}
KIND_LABELS = ["막힘", "결정", "통합", "검증"]


def gh(path):
    req = urllib.request.Request("https://api.github.com" + path, headers={
        "Authorization": "Bearer " + os.environ["GITHUB_TOKEN"],
        "Accept": "application/vnd.github+json", "X-GitHub-Api-Version": "2022-11-28"})
    with urllib.request.urlopen(req) as r:
        return json.loads(r.read())


def paged(path, pages=10):
    out = []
    for p in range(1, pages + 1):
        batch = gh(f"{path}{'&' if '?' in path else '?'}per_page=100&page={p}")
        out += batch
        if len(batch) < 100:
            break
    return out


def sections(body):
    """'## 제목'(PR 템플릿)과 '### 제목'(이슈 양식)을 칸으로 나눈다. HTML 주석과 '---' 아래는 버린다."""
    body = re.sub(r"<!--.*?-->", "", body or "", flags=re.S)
    parts, cur = {}, None
    for ln in body.splitlines():
        if ln.strip() == "---":
            cur = None
            continue
        m = re.match(r"^#{2,3}\s+(.+?)\s*$", ln)
        if m:
            cur = m.group(1).strip()
            parts[cur] = []
        elif cur:
            parts[cur].append(ln)
    return {k: "\n".join(v).strip() for k, v in parts.items()}


def clean(text, limit=160):
    t = re.sub(r"\s+", " ", (text or "").replace("_No response_", "")).strip(" -*")
    if not t or t in ("없음", "해당 없음", "-"):
        return None
    return t[:limit] + ("…" if len(t) > limit else "")


def parse_goals(text):
    """한 줄에 'G04 완료', 'G09: 진행 → 막힘' → {G04: done, G09: blocked}. 상태가 없으면 진행으로 본다."""
    out = {}
    for ln in (text or "").splitlines():
        ids = GOAL_RE.findall(ln)
        if not ids:
            continue
        found, pos = None, -1
        for word, val in STATUS_WORDS:
            i = ln.rfind(word)
            if i > pos:
                found, pos = val, i
        for g in ids:
            out[g] = found or "doing"
    return out


def parse_conns(text):
    checked = [int(n) for n in re.findall(r"-\s*\[[xX]\]\s*(\d+)", text or "")]
    lv = [[int(n), LV[a], LV[b]] for n, a, b in re.findall(r"(\d+)\s*[:：]\s*([○◐●★])[^\n]*?→\s*[^\n]*?([○◐●★])", text or "")]
    return checked, lv


def to_kst(iso):
    t = dt.datetime.fromisoformat(iso.replace("Z", "+00:00")).astimezone(KST)
    return t.strftime("%Y-%m-%d"), t.strftime("%H:%M")


def load_team():
    path = os.path.join(ROOT, "dashboard", "team.json")
    try:
        roles = json.load(open(path, encoding="utf-8")).get("roles", {})
    except FileNotFoundError:
        roles = {}
    return {str(v).lstrip("@").lower(): k for k, v in roles.items() if v}


def who(login, team):
    return team.get((login or "").lower(), login or "?")


def handoff_of(sec, team):
    text = clean(sec.get("다음 사람에게") or sec.get("누구의 도움이 필요한가"), 200)
    if not text:
        return None
    m = re.search(r"@([A-Za-z0-9][A-Za-z0-9-]*)", text)
    if not m:
        return None
    rest = clean(text.replace(m.group(0), "", 1)) or text
    return {"to": who(m.group(1), team), "text": rest}


def build(prs, issues, open_prs, team, today, ref=None):
    records = []
    for pr in prs:
        if not pr.get("merged_at"):
            continue
        sec = sections(pr.get("body"))
        d, t = to_kst(pr["merged_at"])
        conns, lv = parse_conns(sec.get("연결점"))
        rec = {"d": d, "t": t, "who": who(pr["user"]["login"], team), "kind": "PR", "ref": f"#{pr['number']}",
               "title": re.sub(r"\s*\(#\d+\)\s*$", "", pr["title"]), "url": pr.get("html_url"),
               "did": clean(sec.get("한 일")), "goals": parse_goals(sec.get("목표 항목")),
               "conns": conns, "lv": lv, "handoff": handoff_of(sec, team),
               "ev": clean(sec.get("확인 방법 · 증거"), 120), "diff": clean(sec.get("기획서와 다른 점")),
               "_mentions": sorted(set(re.findall(r"#(\d+)", pr.get("body") or "")))}
        records.append({k: v for k, v in rec.items() if v not in (None, [], {})})

    blocked_open = {}
    for it in issues:
        if "pull_request" in it:
            continue
        labels = [l["name"] for l in it.get("labels", [])]
        kind = next((k for k in KIND_LABELS if k in labels), "기록")
        sec = sections(it.get("body"))
        goals = {g: ("blocked" if kind == "막힘" else "doing") for g in GOAL_RE.findall(sec.get("목표 항목") or "")}
        d, t = to_kst(it["created_at"])
        first = next((clean(v) for k, v in sec.items() if clean(v)), None)
        rec = {"d": d, "t": t, "who": who(it["user"]["login"], team), "kind": kind, "ref": f"#{it['number']}",
               "title": re.sub(r"^\[[^\]]+\]\s*", "", it["title"]), "url": it.get("html_url"),
               "did": first, "goals": goals if kind == "막힘" else {}, "handoff": handoff_of(sec, team),
               "_mentions": sorted(set(re.findall(r"#(\d+)", it.get("body") or "")))}
        records.append({k: v for k, v in rec.items() if v not in (None, [], {})})
        if kind == "막힘" and it.get("state") == "open":
            for g in goals:
                blocked_open[g] = rec

    records.sort(key=lambda r: (r["d"], r.get("t", "")))
    status = {}
    for r in records:
        if r["kind"] == "PR":
            status.update(r.get("goals", {}))
    for g in blocked_open:
        if status.get(g) != "done":
            status[g] = "blocked"

    # 넘김은 받은 사람이 나중에 그 PR · 이슈 번호를 언급하거나(예: 관련 이슈 #12) 같은 목표를 진행하면 닫힌다.
    # 14일이 지나면 목록에서 뺀다. 막힘 이슈의 넘김은 그 목표에 묶고, PR의 넘김은 요청으로만 보여 준다.
    handoffs = []
    for i, r in enumerate(records):
        h = r.get("handoff")
        if not h:
            continue
        gl = set(r.get("goals", {}))
        num = r["ref"].lstrip("#")
        closed = any(x["who"] == h["to"] and (num in x.get("_mentions", []) or (gl and gl & set(x.get("goals", {}))))
                     for x in records[i + 1:])
        age = max(0, (dt.date.fromisoformat(today) - dt.date.fromisoformat(r["d"])).days)
        if not closed and age <= 14:
            handoffs.append({"from": r["who"], "to": h["to"], "goal": next(iter(gl), None) if r["kind"] == "막힘" else None,
                             "text": h["text"], "ref": r["ref"], "days": age})

    stale = []
    for pr in open_prs:
        if pr.get("draft"):
            continue
        d, _ = to_kst(pr["created_at"])
        age = (dt.date.fromisoformat(today) - dt.date.fromisoformat(d)).days
        if age >= 2:
            g = parse_goals(sections(pr.get("body")).get("목표 항목"))
            stale.append({"who": who(pr["user"]["login"], team), "ref": f"#{pr['number']}", "title": pr["title"],
                          "days": age, "goal": next(iter(g), None)})

    for r in records:
        r.pop("_mentions", None)
    return {"generatedAt": dt.datetime.now(KST).strftime("%Y-%m-%d %H:%M"), "ref": ref, "today": None,
            "status": status, "handoffs": handoffs, "stale": stale, "records": records[-300:]}


def main():
    out = sys.argv[sys.argv.index("--out") + 1] if "--out" in sys.argv else "data.js"
    team = load_team()
    if "--fixture" in sys.argv:
        f = json.load(open(sys.argv[sys.argv.index("--fixture") + 1], encoding="utf-8"))
        today = f.get("today") or dt.datetime.now(KST).strftime("%Y-%m-%d")
        data = build(f.get("prs", []), f.get("issues", []), f.get("open_prs", []), team, today, f.get("ref"))
        if f.get("today"):
            data["today"] = f["today"]
    else:
        repo = os.environ["GITHUB_REPOSITORY"]
        branch = os.environ.get("BASE_BRANCH", "main")
        today = dt.datetime.now(KST).strftime("%Y-%m-%d")
        prs = paged(f"/repos/{repo}/pulls?state=closed&base={branch}&sort=updated&direction=desc")
        issues = paged(f"/repos/{repo}/issues?state=all&labels=%EA%B8%B0%EB%A1%9D")  # 라벨 '기록'
        open_prs = paged(f"/repos/{repo}/pulls?state=open&base={branch}", pages=3)
        data = build(prs, issues, open_prs, team, today, f"{branch}@{os.environ.get('GITHUB_SHA', '')[:7]}")
    with open(out, "w", encoding="utf-8") as fp:
        fp.write("/* 자동 생성 — .github/dashboard/build_data.py. 직접 고치지 않는다. */\n")
        fp.write("window.ANBU_DATA = " + json.dumps(data, ensure_ascii=False, indent=1) + ";\n")
    print(f"records {len(data['records'])} · goals {len(data['status'])} · handoffs {len(data['handoffs'])} · stale {len(data['stale'])} → {out}")


if __name__ == "__main__":
    main()
