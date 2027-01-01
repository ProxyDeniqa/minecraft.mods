#!/bin/bash
# Проверки бездны без Minecraft: решения зверей и походка. bash tools/test/deep.sh
export LC_ALL=C.UTF-8;D=$(cd "$(dirname "$0")" && pwd);S=$D/../../deepwell/src/main/java/com/proxydeniqa/deepwell;C=$(mktemp -d)
javac -encoding UTF-8 -nowarn -d $C $D/MindTest.java $S/life/*.java $([ -f $D/GaitTest.java ] && echo $D/GaitTest.java $S/client/{Gait,Anatomy}.java) 2>&1 | grep -av "^Picked\|^Note"
java -cp $C MindTest 2>&1 | grep -av "^Picked";[ -f $D/GaitTest.java ] && java -cp $C GaitTest 2>&1 | grep -av "^Picked"
