scoreboard players set #s4 gn.v 1
scoreboard players set #t4 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e4]
scoreboard players set @a[scores={gn.floor=4}] gn.play 1
scoreboard players set @a[scores={gn.floor=4}] gn.part 1
scoreboard players set @a[scores={gn.floor=4}] gn.done 0
scoreboard players set @a[scores={gn.floor=4}] gn.cp 0
scoreboard players set @a[scores={gn.floor=4}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=4}] 0.5 208 12.5 180 0
effect give @a[scores={gn.floor=4}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=4}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=4}] times 5 50 5
title @a[scores={gn.floor=4}] subtitle {"translate": "gnomon.rule4", "color": "yellow"}
title @a[scores={gn.floor=4}] title {"translate": "gnomon.floor4", "color": "gold"}
tellraw @a[scores={gn.floor=4}] {"translate": "gnomon.rule4", "color": "yellow"}
execute as @a[scores={gn.floor=4}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f4 players @a[scores={gn.floor=4}]
bossbar set gnomon:f4 visible true
bossbar set gnomon:f4 name {"translate": "gnomon.floor4"}
