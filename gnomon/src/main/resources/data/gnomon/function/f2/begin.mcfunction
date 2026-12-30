scoreboard players set #s2 gn.v 2
scoreboard players set #t2 gn.v 0
execute store result score #n2 gn.v if entity @a[scores={gn.floor=2,gn.play=1}]
bossbar set gnomon:f2 max 4800
