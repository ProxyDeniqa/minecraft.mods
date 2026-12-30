execute store result score #left1 gn.v if entity @e[tag=gn.mob1]
execute store result bossbar gnomon:f1 value run scoreboard players get #left1 gn.v
execute if score #left1 gn.v matches 0 run function gnomon:f1/next
