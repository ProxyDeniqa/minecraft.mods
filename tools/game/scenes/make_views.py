import sys  # python3 make_views.py виды.txt сцена.txt [слой]
L=sys.argv[3] if len(sys.argv)>3 else "1"
o=["20 /gamerule doDaylightCycle false","20 /gamerule doMobSpawning false","20 /gamerule sendCommandFeedback false","21 /time set 5000","22 /gamemode creative","22 /effect give @s night_vision 1","23 hud 0","24 /ability","30 /deepwell go "+L];o=[x for x in o if 'ability' not in x and 'night_v' not in x];t=36
for i,l in enumerate(open(sys.argv[1]).read().strip().split('\n')):
    p=l.split('|');w=int(p[0])
    if p[1]: o.append(f"{t} /gamemode {'creative' if len(p)>2 and p[2]=='c' else 'spectator'}");o.append(f"{t+2} /execute in deepwell:layer_{L} run tp @s {p[1]}")
    for c in p[3:]: o.append(f"{t+3} {c}")
    t+=w;o.append(f"{t} shot c{i}");t+=3
o.append(f"{t+8} quit");open(sys.argv[2],'w').write('\n'.join(o))
