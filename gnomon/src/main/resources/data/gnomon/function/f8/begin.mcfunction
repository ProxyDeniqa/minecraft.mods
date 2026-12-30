scoreboard players set #s8 gn.v 2
scoreboard players set #t8 gn.v 0
execute store result score #n8 gn.v if entity @a[scores={gn.floor=8,gn.play=1}]
bossbar set gnomon:f8 max 2400
function gnomon:f8/path
fill -7 406 10 7 408 10 minecraft:barrier
tp @a[scores={gn.floor=8,gn.play=1}] 0.5 406 14.5 180 0
function gnomon:f8/show
