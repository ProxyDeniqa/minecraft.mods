execute store result score #x gn.v if entity @e[tag=gn.mob10]
execute if score #x gn.v matches 6.. run return run function gnomon:f10/circles
function gnomon:f10/shade1
execute if score #n10 gn.v matches 1.. run function gnomon:f10/shade1
execute if score #n10 gn.v matches 2.. run function gnomon:f10/shade1
execute if score #n10 gn.v matches 3.. run function gnomon:f10/shade1
execute if score #n10 gn.v matches 4.. run function gnomon:f10/shade1
spreadplayers 0.5 0.5 3 15 under 503 false @e[tag=gn.new]
execute at @e[tag=gn.new] run particle minecraft:large_smoke ~ ~1 ~ 0.3 0.6 0.3 0.02 20
tag @e[tag=gn.new] remove gn.new
