scoreboard players set #s7 gn.v 2
scoreboard players set #t7 gn.v 0
execute store result score #n7 gn.v if entity @a[scores={gn.floor=7,gn.play=1}]
execute positioned 0.5 352 -8.5 run function gnomon:f7/spawn
