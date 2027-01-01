#!/bin/bash
# Кадры оружия робота настоящими шейдерами mechforge.  bash tools/fx_preview/mech.sh OUT.png COLS ШхВ "режим,детали,броня,вставки,неон,тик,камера xyz,цель xyz,fov" ...
# Детали - hex из Build.parts(): цифры справа налево = голова,торс,руки,ноги,крылья,хвост,мотор,ядро; уровни через двоеточие (V.levels). Режимы в MechFilm.java. Цвет берётся из неона.
OUT=$1;COLS=$2;SIZE=$3;shift 3;cd "$(dirname "$0")";S=../../mechforge/src/main/java/com/proxydeniqa/mechforge;C=/tmp/mechfilm;rm -rf $C;mkdir $C
python3 -c 'import moderngl' 2>/dev/null || pip install -q --break-system-packages moderngl
javac -nowarn -d $C MechFilm.java $S/{Build,Legacy,Limbs,MechTuning,Boarding,Upgrade,Price,Skill,Flight,Titans,LairPlan,WreckPlan,Patina}.java $S/client/{Rig,Decor,Worker,Frames,Heads,Hands,Backs,MechPose,MechGeometry,MechMotion}.java $S/client/fx/{Melt,MeltGeometry,FxMesh,FxScene,Chips,Geo,Bodies,Cable}.java 2>&1 | grep -v "^Picked\|^Note" >&2
java -Xmx1g -cp $C com.proxydeniqa.mechforge.client.MechFilm "$@" 2>/tmp/mechfilm.txt | MOD=mechforge python3 gl.py $SIZE "" | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s $SIZE -i - -vf "tile=${COLS}x$((($#+COLS-1)/COLS))" -frames:v 1 $OUT; grep -v "^Picked" /tmp/mechfilm.txt; echo $OUT
