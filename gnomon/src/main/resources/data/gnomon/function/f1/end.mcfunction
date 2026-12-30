title @a[scores={gn.floor=1,gn.part=1}] subtitle {"translate": "gnomon.fail2", "color": "gray"}
title @a[scores={gn.floor=1,gn.part=1}] title {"translate": "gnomon.fail", "color": "red"}
execute in gnomon:tower run kill @e[tag=gn.e1]
bossbar set gnomon:f1 visible false
scoreboard players set #s1 gn.v 0
execute in gnomon:tower run tp @a[scores={gn.floor=1,gn.play=1}] 0.5 64 23.5 180 0
effect clear @a[scores={gn.floor=1,gn.play=1}] minecraft:darkness
scoreboard players set @a[scores={gn.floor=1}] gn.part 0
scoreboard players set @a[scores={gn.floor=1}] gn.done 0
scoreboard players set @a[scores={gn.floor=1}] gn.play 0
