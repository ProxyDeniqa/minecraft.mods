execute store result score #x gn.v run random value -16..16
execute store result score #z gn.v run random value -17..12
execute store result score #y gn.v run random value 1..5
execute store result storage gnomon:tmp x int 1 run scoreboard players get #x gn.v
execute store result storage gnomon:tmp z int 1 run scoreboard players get #z gn.v
execute if score #y gn.v matches 1 run return run function gnomon:f6/black with storage gnomon:tmp
function gnomon:f6/gold with storage gnomon:tmp
