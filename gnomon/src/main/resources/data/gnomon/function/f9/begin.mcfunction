scoreboard players set #s9 gn.v 2
scoreboard players set #t9 gn.v 0
execute store result score #n9 gn.v if entity @a[scores={gn.floor=9,gn.play=1}]
execute positioned 0.5 448 -8.5 run function gnomon:f9/spawn
