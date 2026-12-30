scoreboard players add @s gn.t 1
execute if score @s gn.t matches 25.. run tp @s ~ ~ ~ ~0.7 0
execute if score @s gn.t matches 25.. if score #m4 gn.v matches 0 at @s positioned ~ ~-1 ~ run function gnomon:lib/beam_hit
execute if score @s gn.t matches 225.. run kill @s
