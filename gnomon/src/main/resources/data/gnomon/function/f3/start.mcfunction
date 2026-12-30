scoreboard players set #s3 gn.v 1
scoreboard players set #t3 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e3]
scoreboard players set @a[scores={gn.floor=3}] gn.play 1
scoreboard players set @a[scores={gn.floor=3}] gn.part 1
scoreboard players set @a[scores={gn.floor=3}] gn.done 0
scoreboard players set @a[scores={gn.floor=3}] gn.cp 0
scoreboard players set @a[scores={gn.floor=3}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=3}] 0.5 160 12.5 180 0
effect give @a[scores={gn.floor=3}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=3}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=3}] times 5 50 5
title @a[scores={gn.floor=3}] subtitle {"translate": "gnomon.rule3", "color": "yellow"}
title @a[scores={gn.floor=3}] title {"translate": "gnomon.floor3", "color": "gold"}
tellraw @a[scores={gn.floor=3}] {"translate": "gnomon.rule3", "color": "yellow"}
execute as @a[scores={gn.floor=3}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f3 players @a[scores={gn.floor=3}]
bossbar set gnomon:f3 visible true
bossbar set gnomon:f3 name {"translate": "gnomon.floor3"}
