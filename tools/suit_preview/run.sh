#!/bin/bash
# Suit test scene with the REAL mod code and shaders (28 s): assemble, launch, boost, pulses, beam, slam, shield, swarm.
# Stills: bash tools/suit_preview/run.sh stills 1.2,4,6,9.4     (seconds)  -> /tmp/suit_fx.png
# Video:  bash tools/suit_preview/run.sh video                  -> /tmp/suit_fx.mp4 (a few minutes, with sound)
cd "$(dirname "$0")"; python3 -c 'import moderngl' 2>/dev/null || pip install -q --break-system-packages moderngl
S=../../kairossuit/src/main/java/com/proxydeniqa/kairos; rm -rf /tmp/suitcls; mkdir /tmp/suitcls
javac -nowarn -d /tmp/suitcls SuitFilm.java $S/SuitTuning.java $S/client/{VoxelGrid,SuitGeometry,SuitMotion,SuitRig}.java $S/client/fx/{Geo,FxMesh,SuitScene}.java 2>&1 | grep -v "^Picked\|^Note" >&2
go() { java -Xmx1500m -cp /tmp/suitcls SuitFilm "$2" 2>/tmp/suit_err.txt | python3 gl.py $1; grep -v Picked /tmp/suit_err.txt | head -5 >&2; }
if [ "$1" = video ]; then
  Z=${2:-1280x720}; go $Z "" | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s $Z -r 30 -i - -c:v libx264 -crf 18 -pix_fmt yuv420p /tmp/suit_v.mp4
  python3 audio.py && ffmpeg -v error -y -i /tmp/suit_v.mp4 -i /tmp/suit_track.wav -c:v copy -c:a aac -b:a 160k -shortest -movflags +faststart /tmp/suit_fx.mp4; echo /tmp/suit_fx.mp4
else
  n=$(echo $2 | tr ',' '\n' | wc -l); go 960x540 $2 | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 960x540 -i - -vf "tile=2x$(((n+1)/2))" -frames:v 1 /tmp/suit_fx.png; echo /tmp/suit_fx.png
fi
