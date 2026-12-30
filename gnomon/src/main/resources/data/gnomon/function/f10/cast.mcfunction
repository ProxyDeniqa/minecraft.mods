scoreboard players set #cd10 gn.v 85
execute if score #ph10 gn.v matches 3 run scoreboard players set #cd10 gn.v 65
execute if score #ph10 gn.v matches 1 run return run function gnomon:f10/cast1
execute if score #ph10 gn.v matches 2 run return run function gnomon:f10/cast2
execute if score #ph10 gn.v matches 3 run return run function gnomon:f10/cast3
