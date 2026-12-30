scoreboard players set #s1 gn.v 1
scoreboard players set #t1 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e1]
scoreboard players set @a[scores={gn.floor=1}] gn.play 1
scoreboard players set @a[scores={gn.floor=1}] gn.part 1
scoreboard players set @a[scores={gn.floor=1}] gn.done 0
scoreboard players set @a[scores={gn.floor=1}] gn.cp 0
scoreboard players set @a[scores={gn.floor=1}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=1}] 0.5 64 12.5 180 0
effect give @a[scores={gn.floor=1}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=1}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=1}] times 5 50 5
title @a[scores={gn.floor=1}] subtitle {"translate": "gnomon.rule1", "color": "yellow"}
title @a[scores={gn.floor=1}] title {"translate": "gnomon.floor1", "color": "gold"}
tellraw @a[scores={gn.floor=1}] {"translate": "gnomon.rule1", "color": "yellow"}
execute as @a[scores={gn.floor=1}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f1 players @a[scores={gn.floor=1}]
bossbar set gnomon:f1 visible true
bossbar set gnomon:f1 name {"translate": "gnomon.floor1"}
