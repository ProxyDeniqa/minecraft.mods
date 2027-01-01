#!/bin/bash
# Проверки mechforge без Minecraft: код сборки, меню ангара, физика, приёмы. bash tools/test/run.sh
export LC_ALL=C.UTF-8;D=$(cd "$(dirname "$0")" && pwd);S=$D/../../mechforge/src/main/java/com/proxydeniqa/mechforge;C=$(mktemp -d);cd $C
javac -encoding UTF-8 -nowarn -d $C $D/{CodeTest,MenuTest,PhysTest,SkillTest,BalanceTest,LimbTest,TitanTest,LegTest,FindsTest,PixelTest,NumbersTest}.java $S/{Build,Legacy,Limbs,MechTuning,BuildCode,Upgrade,Price,Budget,Skill,Flight,Titans,LairPlan,WreckPlan,Patina,Numbers}.java $S/client/{ForgeLayout,Rig,Decor,Worker,Frames,Heads,Hands,Backs,MechPose,MechGeometry,MechMotion}.java $S/client/fx/{Bodies,Cable,Chips}.java 2>&1 | grep -v "^Picked\|^Note"
[ -e $C/com/proxydeniqa/mechforge/client/PixelTest.class ]||{ echo "НЕ СОБРАЛОСЬ";exit 1;}
# Проверки не зависят друг от друга: идут по четыре сразу, вывод собирается по порядку.
R=$S/../../../../resources;P=com.proxydeniqa.mechforge.client;n=0
t(){ n=$((n+1));while [ $(jobs -rp|wc -l) -ge 4 ];do sleep 0.2;done;java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp $C "$@" >$(printf $C/out%02d $n) 2>&1 & }
[ "$1" = write ]&&java -Dstdout.encoding=UTF-8 -cp $C NumbersTest $R/data/mechforge/robots write
t CodeTest;t MenuTest;t PhysTest;t SkillTest $R/assets/mechforge/lang;t LimbTest;t BalanceTest;t TitanTest;t $P.LegTest;t $P.FindsTest $R;t $P.PixelTest;t NumbersTest $R/data/mechforge/robots
wait;cat $C/out*|grep -v "^Picked"
