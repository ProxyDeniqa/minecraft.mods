cd ~/g; ./build.sh; rm -rf run/wpit; cp -r run/world run/wpit; rm -rf run/wpit/{region,entities,poi,dimensions}; mkdir run/wpit/region; cp ~/w/r.*.mca run/wpit/region/; chmod -R u+w run/wpit
(cat /tmp/sp2; echo level-name=wpit; echo max-tick-time=-1) > run/server.properties; export EXTRA=":deepwell%%$HOME/g/deep"; : > s6.log
(sleep 26; echo "deepwell pit dig"; for i in $(seq 60); do sleep 3; grep -q "pit is open" s6.log && break; done; echo "execute in minecraft:overworld run forceload add -200 -30 20 170"; sleep 45; echo "save-all flush"; sleep 15; echo stop) | timeout 420 ./run.sh server --nogui > s6.log 2>&1
grep -E "deepwell\]" s6.log | cut -c1-170; cp /tmp/sp run/server.properties
