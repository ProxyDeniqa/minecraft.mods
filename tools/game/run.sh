#!/bin/bash
# run.sh client|server [args]
G=~/g; S=$1; shift; cd $G/run
MODS="bootstraplauncher securejarhandler asm-commons asm-util asm-analysis asm-tree asm-9 JarJarFileSystems"
MP=""; for m in $MODS; do MP="$MP:$(ls $G/libs/$m*.jar)"; done
CP="$G/neoforge-21.1.249.jar:$G/neoforge-21.1.249-client-extra.jar:$(ls -d $G/libs/*.jar | tr '\n' ':')"
echo "$CP" | tr ':' '\n' | grep . > $G/legacy.txt
export MOD_CLASSES="mechforge%%$G/cls$EXTRA"
exec java -Xmx3G -p "${MP#:}" --add-modules ALL-MODULE-PATH --add-opens java.base/java.util.jar=cpw.mods.securejarhandler --add-opens java.base/java.lang.invoke=cpw.mods.securejarhandler --add-exports java.base/sun.security.util=cpw.mods.securejarhandler --add-exports jdk.naming.dns/com.sun.jndi.dns=java.naming \
 -Djava.net.preferIPv6Addresses=system -DignoreList=mixinextras-neoforge-0.5.3.jar,client-extra,neoforge- -DlegacyClassPath.file=$G/legacy.txt -Dneoforge.enableGameTest=true -Dorg.lwjgl.librarypath=$G/nat -Dorg.lwjgl.util.Debug=false $JOPT -cp "$CP" cpw.mods.bootstraplauncher.BootstrapLauncher \
 --launchTarget forge${S}dev --gameDir . --fml.fmlVersion 4.0.44 --fml.mcVersion 1.21.1 --fml.neoForgeVersion 21.1.249 --fml.neoFormVersion 20240808.144430 $([ $S = client ] && echo --version 21.1.249 --assetIndex 17 --assetsDir $G/assets --username Dev) "$@"
