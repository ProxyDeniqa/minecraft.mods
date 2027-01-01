#!/bin/bash
# build.sh : compile mechforge against the real game into ~/g/cls (classes + resources)
G=~/g; K=/home/claude/kit/mods-kit; export LC_ALL=C.UTF-8
rm -rf $G/cls; mkdir -p $G/cls
CP="$G/neoforge-21.1.249.jar:$(ls -d $G/libs/*.jar | tr '\n' ':')"
javac -nowarn -encoding UTF-8 -proc:none -Xdiags:compact -Xmaxerrs 100 -d $G/cls -cp "$CP" $(find $K/mechforge/src/main/java $@ -name '*.java') 2>&1 | grep -v '^Note\|^Picked' | cut -c1-260 | head -60
cp -r $K/mechforge/src/main/resources/. $G/cls/
rm -rf $G/deep; mkdir -p $G/deep/META-INF; javac -nowarn -encoding UTF-8 -proc:none -Xdiags:compact -Xmaxerrs 60 -d $G/deep -cp "$G/cls:$CP" $(find $K/deepwell/src/main/java -name "*.java") 2>&1 | grep -v "^Note\|^Picked" | cut -c1-260 | head -60
cp -r $K/deepwell/src/main/resources/. $G/deep/
mkdir -p $G/cls/META-INF; for m in "mechforge cls" "deepwell deep"; do set -- $m; python3 - $K/$1 $G/$2 <<'P'
import sys,re
m,o=sys.argv[1:]
p=dict(l.strip().split('=',1) for l in open(m+'/gradle.properties') if '=' in l and l[0]!='#')
t=open(m+'/src/main/templates/META-INF/neoforge.mods.toml').read()
open(o+'/META-INF/neoforge.mods.toml','w').write(re.sub(r'\$\{(\w+)\}',lambda x:p[x[1]],t))
P
done
