scoreboard players add @s gn.cp 1
execute if score @s gn.cp matches 3 run return run execute at @s run function gnomon:f2/solo
title @s actionbar {"translate": "gnomon.cp", "color": "green"}
playsound minecraft:block.note_block.chime master @s ~ ~ ~ 1 1.5
