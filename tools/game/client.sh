#!/bin/bash
# client.sh script.txt [timeout] : run the real client on world "probe", log ~/g/c.log
cd ~/g; [ -n "$KEEP" ] || { rm -rf run/saves/probe; cp -r run/${WORLD:-world} run/saves/probe; }; export EXTRA=":probe%%$HOME/g/probe/cls:mechforge%%$HOME/g/dev/cls$([ -z "$SOLO" ] && echo ":deepwell%%$HOME/g/deep")" JOPT="-Dprobe=$1 -Dorg.lwjgl.system.allocator=system" LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null
timeout ${2:-240} xvfb-run -a -s "-screen 0 1280x720x24" ./run.sh client --width 960 --height 540 --quickPlaySingleplayer probe > c.log 2>&1
echo "exit $?"; grep -nE '\[probe\]|ERROR|FATAL|Exception|Caused|\[mechforge\]' c.log | grep -vE 'yggdrasil|Realms|authlib|UnknownHost|MinecraftClientEx' | cut -c1-230 | head -${3:-50}
