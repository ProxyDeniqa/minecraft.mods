scoreboard players add #w1 gn.v 1
execute if score #w1 gn.v matches 4.. run return run function gnomon:f1/guardian
execute if score #w1 gn.v matches 1 run function gnomon:f1/w1
execute if score #w1 gn.v matches 2 run function gnomon:f1/w2
execute if score #w1 gn.v matches 3 run function gnomon:f1/w3
execute store result score #mx1 gn.v if entity @e[tag=gn.mob1]
execute store result bossbar gnomon:f1 max run scoreboard players get #mx1 gn.v
