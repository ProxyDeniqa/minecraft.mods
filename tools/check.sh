#!/bin/bash
# bash tools/check.sh <mod>   Type-check against stubs of Minecraft/NeoForge (the real game is not reachable from the sandbox).
R=$(cd "$(dirname "$0")/.." && pwd); T=$R/tools
[ -f $T/stubs/.ok ] && [ $T/stubs/.ok -nt $T/stubs.py ] && [ $T/stubs/.ok -nt $T/stubs2.py ] || { python3 $T/stubs.py && python3 $T/stubs2.py >/dev/null && touch $T/stubs/.ok; }
rm -rf /tmp/chk; mkdir /tmp/chk
javac -nowarn -Xdiags:compact -Xmaxerrs 200 -d /tmp/chk $(find $T/stubs $R/$1/src/main/java -name '*.java') 2>&1 | grep -v "^Picked\|^Note" | cut -c1-300 | head -60
for j in $(find $R/$1/src/main/resources -name '*.json'); do python3 -m json.tool $j >/dev/null || echo "BAD JSON $j"; done
echo "checked $1"
