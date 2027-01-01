#!/bin/bash
# Renders the beam scene with the REAL mod shaders (software OpenGL).
# Stills:  bash tools/fx_preview/run.sh stills 90,200,266,274      -> /tmp/fx.png  (frame numbers, 30 fps, 0..737)
# Video:   bash tools/fx_preview/run.sh video                      -> /tmp/fx.mp4  (about a minute, with sound)
[ "$3" = show ] && SHOW=show   # third word "show" = sleep, walk, shock field, meteor instead of the beam
[ "$3" = board ] && SHOW=board && export FOG=1
[ "$3" = trailer ] && SHOW=trailer && export FOG=1   # "trailer" = the whole trailer (mix and titles: trailer.py)
cd "$(dirname "$0")"; python3 -c 'import moderngl' 2>/dev/null || pip install -q --break-system-packages moderngl
S=../../dragonphone/src/main/java/com/proxydeniqa/dragonphone; rm -rf /tmp/fxcls; mkdir /tmp/fxcls
javac -nowarn -d /tmp/fxcls Film.java Show.java Trailer.java Board.java $S/Melt.java $S/Boarding.java $S/DragonTuning.java $S/client/{Geo,DragonPose,CyberGeometry,BoxBuilder,Chips,MeltGeometry,DragonMotion,FxMesh,FxScene}.java 2>&1 | grep -v "^Picked\|^Note" >&2
go() { java -Xmx2g -cp /tmp/fxcls Film $SHOW 2>/tmp/fxerr.txt | python3 gl.py $1 "$2"; }
if [ "$1" = video ]; then
  Z=1280x720; [ "$SHOW" = trailer ] && Z=1920x1080; go $Z "" | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s $Z -r 30 -i - -c:v libx264 -crf 18 -pix_fmt yuv420p /tmp/fx_v.mp4
  [ -d ../snd ] || python3 ../sounds_nox.py >/dev/null; [ "$SHOW" = trailer ] && exec python3 trailer.py
  python3 audio.py $SHOW
  ffmpeg -v error -y -i /tmp/fx_v.mp4 -i ../snd/beam_track.wav -c:v copy -c:a aac -shortest -movflags +faststart /tmp/fx.mp4; echo /tmp/fx.mp4
else
  n=$(echo $2 | tr ',' '\n' | wc -l); go 960x540 $2 | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 960x540 -i - -vf "tile=2x$(((n+1)/2))" -frames:v 1 /tmp/fx.png; echo /tmp/fx.png
fi
