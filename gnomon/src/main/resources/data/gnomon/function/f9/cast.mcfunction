scoreboard players set #cd9 gn.v 85
execute store result score #a gn.v run random value 0..3
execute if score #a gn.v matches 0 run return run function gnomon:f9/beams
execute if score #a gn.v matches 1 run return run function gnomon:f9/prisms
execute if score #a gn.v matches 2 run return run function gnomon:f9/starfall
execute if score #a gn.v matches 3 run return run function gnomon:f9/wavefx
