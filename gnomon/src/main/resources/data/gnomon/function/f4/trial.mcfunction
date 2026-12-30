execute unless entity @e[type=zombie,tag=gn.boss4] run return run function gnomon:f4/win
execute as @e[type=zombie,tag=gn.boss4,limit=1] at @s run function gnomon:f4/boss
execute store result bossbar gnomon:f4 value run scoreboard players get #hp4 gn.v
