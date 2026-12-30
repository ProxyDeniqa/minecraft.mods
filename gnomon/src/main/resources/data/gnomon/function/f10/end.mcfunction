title @a[scores={gn.floor=10,gn.part=1}] subtitle {"translate": "gnomon.fail2", "color": "gray"}
title @a[scores={gn.floor=10,gn.part=1}] title {"translate": "gnomon.fail", "color": "red"}
execute in gnomon:tower run kill @e[tag=gn.e10]
bossbar set gnomon:f10 visible false
scoreboard players set #s10 gn.v 0
execute in gnomon:tower run tp @a[scores={gn.floor=10,gn.play=1}] 0.5 496 23.5 180 0
effect clear @a[scores={gn.floor=10,gn.play=1}] minecraft:darkness
scoreboard players set @a[scores={gn.floor=10}] gn.part 0
scoreboard players set @a[scores={gn.floor=10}] gn.done 0
scoreboard players set @a[scores={gn.floor=10}] gn.play 0
