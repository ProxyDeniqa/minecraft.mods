execute unless entity @e[type=zombie,tag=gn.boss10] run return run function gnomon:f10/guardian
execute as @e[type=zombie,tag=gn.boss10,limit=1] at @s run function gnomon:f10/boss
execute store result bossbar gnomon:f10 value run scoreboard players get #hp10 gn.v
