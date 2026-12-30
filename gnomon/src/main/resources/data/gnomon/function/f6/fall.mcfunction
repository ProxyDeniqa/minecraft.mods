tp @s ~ ~-0.3 ~ ~8 ~
scoreboard players add @s gn.t 1
execute if score @s gn.t matches 112.. run return run function gnomon:f6/miss
execute at @s positioned ~ ~-1 ~ if entity @a[scores={gn.floor=6,gn.play=1},distance=..1.9] run function gnomon:f6/catch
