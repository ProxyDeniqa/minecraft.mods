execute unless entity @e[type=zombie,tag=gn.boss7] run return run function gnomon:f7/win
execute as @e[type=zombie,tag=gn.boss7,limit=1] at @s run function gnomon:f7/boss
execute store result bossbar gnomon:f7 value run scoreboard players get #hp7 gn.v
