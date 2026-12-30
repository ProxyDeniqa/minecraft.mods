scoreboard players set #s7 gn.v 1
scoreboard players set #t7 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e7]
scoreboard players set @a[scores={gn.floor=7}] gn.play 1
scoreboard players set @a[scores={gn.floor=7}] gn.part 1
scoreboard players set @a[scores={gn.floor=7}] gn.done 0
scoreboard players set @a[scores={gn.floor=7}] gn.cp 0
scoreboard players set @a[scores={gn.floor=7}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=7}] 0.5 352 12.5 180 0
effect give @a[scores={gn.floor=7}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=7}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=7}] times 5 50 5
title @a[scores={gn.floor=7}] subtitle {"translate": "gnomon.rule7", "color": "yellow"}
title @a[scores={gn.floor=7}] title {"translate": "gnomon.floor7", "color": "gold"}
tellraw @a[scores={gn.floor=7}] {"translate": "gnomon.rule7", "color": "yellow"}
execute as @a[scores={gn.floor=7}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f7 players @a[scores={gn.floor=7}]
bossbar set gnomon:f7 visible true
bossbar set gnomon:f7 name {"translate": "gnomon.floor7"}
