#!/bin/bash
# bash tools/game/setup.sh [папка] - раскладывает настоящую игру (обычно в ~/g). Сначала скопировать с ПК файлы из pc_files.txt.
T=$(cd "$(dirname "$0")" && pwd); K=$(cd "$T/../.." && pwd); G=~/g; U=/mnt/user-data/uploads/caches
mkdir -p $G/{libs,run/saves,assets/indexes,nat} $G/probe/{src/probe,cls/META-INF} $G/dev/{cls,src/com/proxydeniqa/mechforge}
cp $T/*.sh $T/sheet.py $G/; cp $T/nat/* $G/nat/; cp $T/options.txt $G/run/; cp $T/probe/Probe.java $G/probe/src/probe/; cp $T/probe/neoforge.mods.toml $G/probe/cls/META-INF/; cp $T/dev/DevKit.java $G/dev/src/com/proxydeniqa/mechforge/
sed -i "s|/home/claude/kit/mods-kit|$K|" $G/build.sh
find $U/modules-2 -name '*.jar' ! -name '*userdev*' ! -name '*universal*' -exec cp {} $G/libs/ \;
cp $U/neoformruntime/intermediate_results/sources*.jar $G/neoforge-21.1.249.jar; cp $U/neoformruntime/intermediate_results/strip*.jar $G/neoforge-21.1.249-client-extra.jar
echo '{"objects":{}}' > $G/assets/indexes/17.json; echo eula=true > $G/run/eula.txt
printf 'online-mode=false\nlevel-type=minecraft\\:flat\nspawn-monsters=false\ngamemode=creative\nmax-tick-time=-1\n' > $G/run/server.properties
cd $G; ./build.sh; ./dev.sh; (sleep 40; echo stop) | timeout 120 ./run.sh server --nogui > s.log 2>&1; grep -E 'Done|FATAL' s.log
