scoreboard players operation #m gn.v = #t6 gn.v
scoreboard players operation #m gn.v %= #c7 gn.v
execute if score #m gn.v matches 0 run function gnomon:f6/tock
execute as @e[type=item_display,tag=gn.fall] at @s run function gnomon:f6/fall
execute store result bossbar gnomon:f6 value run scoreboard players get #got6 gn.v
scoreboard players set #left gn.v 2000
scoreboard players operation #left gn.v -= #t6 gn.v
scoreboard players operation #left gn.v /= #c20 gn.v
title @a[scores={gn.floor=6}] actionbar [{"translate": "gnomon.stars", "color": "gold"},{"score":{"name":"#got6","objective":"gn.v"},"color":"white"},{"text":" / "},{"score":{"name":"#need6","objective":"gn.v"}},{"text":"   ⌛ "},{"score":{"name":"#left","objective":"gn.v"}}]
execute if score #got6 gn.v >= #need6 gn.v run return run function gnomon:f6/guardian
execute if score #t6 gn.v matches 2000.. run return run function gnomon:f6/end
