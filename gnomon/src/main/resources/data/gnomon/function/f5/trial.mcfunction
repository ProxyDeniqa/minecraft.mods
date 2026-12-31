scoreboard players operation #m gn.v = #t5 gn.v
scoreboard players operation #m gn.v %= #c40 gn.v
execute if score #m gn.v matches 0 if score #t5 gn.v matches 1..600 run function gnomon:f5/wave
scoreboard players operation #m gn.v = #t5 gn.v
scoreboard players operation #m gn.v %= #c25 gn.v
execute if score #m gn.v matches 0 if score #t5 gn.v matches 601..1200 run function gnomon:f5/wave
scoreboard players operation #m gn.v = #t5 gn.v
scoreboard players operation #m gn.v %= #c15 gn.v
execute if score #m gn.v matches 0 if score #t5 gn.v matches 1201..1740 run function gnomon:f5/wave
execute if score #t5 gn.v matches 400 run function gnomon:f5/shade
execute if score #t5 gn.v matches 800 run function gnomon:f5/shade
execute if score #t5 gn.v matches 1100 run function gnomon:f5/shade
execute if score #t5 gn.v matches 1400 run function gnomon:f5/shade
execute as @e[type=phantom,tag=gn.moth] at @s run function gnomon:f5/move
execute store result bossbar gnomon:f5 value run scoreboard players get #hp5 gn.v
particle minecraft:flame 0.5 258.9 0.5 0.05 0.1 0.05 0.005 1
execute if score #hp5 gn.v matches ..0 run return run function gnomon:f5/end
execute if score #t5 gn.v matches 1800.. run return run function gnomon:f5/guardian
scoreboard players set #left gn.v 1800
scoreboard players operation #left gn.v -= #t5 gn.v
scoreboard players operation #left gn.v /= #c20 gn.v
title @a[scores={gn.floor=5}] actionbar [{"translate": "gnomon.dawnin", "color": "gold"},{"score":{"name":"#left","objective":"gn.v"},"color":"white"}]
