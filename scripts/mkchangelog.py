#!/usr/bin/python3

import os, re, subprocess, sys
# Repo root: the first argument if given, else the folder above this script.
repo = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
d = os.path.join(repo, "metadata/en-US/changelogs")
def git(*a):
    return subprocess.run(["git", "-C", repo, *a], capture_output=True, text=True).stdout
# date each versionCode first appeared in app/build.gradle.kts
dates = {}
for line in git("log", "--reverse", "--format=DATE:%ad", "--date=short", "-p", "--", "app/build.gradle.kts").splitlines():
    if line.startswith("DATE:"): cur = line[5:]
    else:
        m = re.match(r"\+\s*versionCode\s*=\s*(\d+)", line)
        if m: dates.setdefault(int(m.group(1)), cur)
codes = sorted((int(f[:-4]) for f in os.listdir(d) if f.endswith(".txt")), reverse=True)
out = ["# Changelog", "",
       "All notable user-facing changes to Z2M Dash, newest first. Generated from",
       "`metadata/en-US/changelogs/<versionCode>.txt`; dates are when each versionCode",
       "first appeared in `app/build.gradle.kts` (or when its changelog was added).", ""]
for c in codes:
    date = dates.get(c) or git("log", "--diff-filter=A", "--format=%ad", "--date=short", "--", f"metadata/en-US/changelogs/{c}.txt").split()[-1:] 
    if isinstance(date, list): date = date[0] if date else ""
    out.append(f"## 0.0.{c} (versionCode {c})" + (f" – {date}" if date else ""))
    out.append("")
    for l in open(os.path.join(d, f"{c}.txt"), encoding="utf-8").read().strip().splitlines():
        l = l.strip()
        if not l: continue
        l = re.sub(r"^[-*•]\s*", "", l)
        out.append(f"- {l}")
    out.append("")
open(os.path.join(repo, "CHANGELOG.md"), "w", encoding="utf-8").write("\n".join(out))
print(len(codes), "versions;", sum(1 for c in codes if c not in dates), "dated by file-add")
