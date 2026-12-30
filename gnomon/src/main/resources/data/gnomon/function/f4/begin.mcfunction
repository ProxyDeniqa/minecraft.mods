scoreboard players set #s4 gn.v 2
scoreboard players set #t4 gn.v 0
execute store result score #n4 gn.v if entity @a[scores={gn.floor=4,gn.play=1}]
execute positioned 0.5 208 -8.5 run function gnomon:f4/spawn
