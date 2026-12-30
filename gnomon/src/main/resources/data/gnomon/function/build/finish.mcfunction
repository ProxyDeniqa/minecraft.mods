scoreboard players set #b gn.v 100
scoreboard players set #ld gn.v 0
execute as @a[scores={gn.wait=1}] at @s run function gnomon:player/enter
