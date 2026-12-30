scoreboard players set #cd7 gn.v 75
execute store result score #a gn.v run random value 0..3
execute if score #a gn.v matches 0 run return run function gnomon:f7/wavefx
execute if score #a gn.v matches 1 run return run function gnomon:f7/vanish
execute if score #a gn.v matches 2 run return run function gnomon:f7/circles
execute if score #a gn.v matches 3 run return run function gnomon:f7/dash
