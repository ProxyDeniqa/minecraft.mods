"""Выносит важные строки лога в аннотации GitHub. report.py ЗАГОЛОВОК ЛОГ РЕГЭКСП [ok-строка]"""
import re, sys
title, path, pattern = sys.argv[1:4]
lines = open(path, encoding="utf-8", errors="replace").read().splitlines()
ok = len(sys.argv) > 4 and any(sys.argv[4] in l for l in lines)
keep = set()
for i, l in enumerate(lines):
    if re.search(pattern, l): keep.update(range(i, min(len(lines), i + 3)))
text = "\n".join(lines[i][:300] for i in sorted(keep)) or "\n".join(lines[-40:])
for n in range(0, min(len(text), 24000), 3500):
    c = text[n:n + 3500].replace("%", "%25").replace("\r", "").replace("\n", "%0A")
    print(f"::{'notice' if ok else 'error'} title={title} {n // 3500 + 1}::{c}")
sys.exit(0 if ok else 1)
