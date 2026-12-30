execute store result score #a gn.v run random value 0..4
execute if score #a gn.v matches 0 run return run function gnomon:f10/beams
execute if score #a gn.v matches 1 run return run function gnomon:f10/starfall
execute if score #a gn.v matches 2 run return run function gnomon:f10/vanish
execute if score #a gn.v matches 3 run return run function gnomon:f10/prisms
execute if score #a gn.v matches 4 run return run function gnomon:f10/wavefx
