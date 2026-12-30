scoreboard players set #s8 gn.v 1
scoreboard players set #t8 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e8]
scoreboard players set @a[scores={gn.floor=8}] gn.play 1
scoreboard players set @a[scores={gn.floor=8}] gn.part 1
scoreboard players set @a[scores={gn.floor=8}] gn.done 0
scoreboard players set @a[scores={gn.floor=8}] gn.cp 0
scoreboard players set @a[scores={gn.floor=8}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=8}] 0.5 406 14.5 180 0
effect give @a[scores={gn.floor=8}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=8}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=8}] times 5 50 5
title @a[scores={gn.floor=8}] subtitle {"translate": "gnomon.rule8", "color": "yellow"}
title @a[scores={gn.floor=8}] title {"translate": "gnomon.floor8", "color": "gold"}
tellraw @a[scores={gn.floor=8}] {"translate": "gnomon.rule8", "color": "yellow"}
execute as @a[scores={gn.floor=8}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f8 players @a[scores={gn.floor=8}]
bossbar set gnomon:f8 visible true
bossbar set gnomon:f8 name {"translate": "gnomon.floor8"}
