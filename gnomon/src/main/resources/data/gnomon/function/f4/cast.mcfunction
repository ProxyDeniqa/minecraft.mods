scoreboard players set #cd4 gn.v 80
execute store result score #a gn.v run random value 0..2
execute if score #a gn.v matches 0 run return run function gnomon:f4/circles
execute if score #a gn.v matches 1 run return run function gnomon:f4/dash
execute if score #a gn.v matches 2 run return run function gnomon:f4/shades
