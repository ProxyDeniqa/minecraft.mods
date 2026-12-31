execute unless entity @e[type=zombie,tag=gn.boss9] run return run function gnomon:f9/guardian
execute as @e[type=zombie,tag=gn.boss9,limit=1] at @s run function gnomon:f9/boss
execute store result bossbar gnomon:f9 value run scoreboard players get #hp9 gn.v
