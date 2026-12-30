scoreboard players set #s10 gn.v 2
scoreboard players set #t10 gn.v 0
execute store result score #n10 gn.v if entity @a[scores={gn.floor=10,gn.play=1}]
execute positioned 0.5 496 -8.5 run function gnomon:f10/spawn
