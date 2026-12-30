effect give @a[scores={gn.floor=10,gn.play=1}] minecraft:darkness 4 0 true
particle minecraft:witch ~ ~1.2 ~ 0.5 1 0.5 0.1 60
playsound minecraft:entity.illusioner.mirror_move hostile @a[distance=..60] ~ ~ ~ 2 0.7
execute at @r[scores={gn.floor=10,gn.play=1}] rotated ~ 0 positioned ^ ^ ^-3 if block ~ ~ ~ #gnomon:open if block ~ ~1 ~ #gnomon:open run tp @e[type=zombie,tag=gn.boss10,limit=1] ~ ~ ~ ~ 0
