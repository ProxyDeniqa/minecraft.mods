execute if score #b gn.v matches 100 run return run function gnomon:player/enter
scoreboard players set @s gn.wait 1
execute if score #b gn.v matches 0 run function gnomon:build/begin
