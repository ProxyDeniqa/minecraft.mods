"""Turns a build or server log into a readable GitHub annotation."""
import re, sys

title, path = sys.argv[1], sys.argv[2]
lines = open(path, encoding="utf-8", errors="replace").read().splitlines()
selftest = "--selftest" in sys.argv
pattern = r"SELFTEST|/ERROR\]|/FATAL\]|Exception|Caused by|Couldn't|Failed to|failed" if selftest else r"error:|warning: \[removal|FAILURE|went wrong|Could not|symbol:|location:|Caused by|\^$"
keep = set()
for i, line in enumerate(lines):
    if re.search(pattern, line):
        keep.update(range(i, min(len(lines), i + (3 if selftest else 2))))
text = "\n".join(lines[i][:400] for i in sorted(keep)) or "\n".join(lines[-40:])
done = any("SELFTEST DONE problems=0" in l for l in lines)
bad = not selftest or not done
esc = lambda s: s.replace("%", "%25").replace("\r", "").replace("\n", "%0A")
chunks = [text[i:i + 3500] for i in range(0, min(len(text), 28000), 3500)]
for n, c in enumerate(chunks, 1):
    print(f"::{'error' if bad else 'notice'} title={title} {n}/{len(chunks)}::{esc(c)}")
sys.exit(1 if bad else 0)
