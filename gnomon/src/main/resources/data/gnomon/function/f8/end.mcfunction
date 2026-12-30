title @a[scores={gn.floor=8,gn.part=1}] subtitle {"translate": "gnomon.fail2", "color": "gray"}
title @a[scores={gn.floor=8,gn.part=1}] title {"translate": "gnomon.fail", "color": "red"}
execute in gnomon:tower run kill @e[tag=gn.e8]
bossbar set gnomon:f8 visible false
scoreboard players set #s8 gn.v 0
execute in gnomon:tower run tp @a[scores={gn.floor=8,gn.play=1}] 0.5 400 23.5 180 0
effect clear @a[scores={gn.floor=8,gn.play=1}] minecraft:darkness
scoreboard players set @a[scores={gn.floor=8}] gn.part 0
scoreboard players set @a[scores={gn.floor=8}] gn.done 0
scoreboard players set @a[scores={gn.floor=8}] gn.play 0
