execute if score @s gn.play matches 1 if score @s gn.floor matches 2 run return run function gnomon:item/blocked
execute if score @s gn.play matches 1 if score @s gn.floor matches 8 run return run function gnomon:item/blocked
scoreboard players set @s gn.cd 100
particle minecraft:witch ~ ~1 ~ 0.3 0.6 0.3 0.1 40
scoreboard players set #ray gn.v 16
execute rotated ~ 0 run function gnomon:item/dusk_step
execute at @s run particle minecraft:witch ~ ~1 ~ 0.3 0.6 0.3 0.1 40
execute at @s run playsound minecraft:entity.enderman.teleport player @a ~ ~ ~ 0.7 1.3
effect give @s minecraft:speed 2 1 true
