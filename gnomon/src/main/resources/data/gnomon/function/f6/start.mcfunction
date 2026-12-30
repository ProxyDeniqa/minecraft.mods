scoreboard players set #s6 gn.v 1
scoreboard players set #t6 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e6]
scoreboard players set @a[scores={gn.floor=6}] gn.play 1
scoreboard players set @a[scores={gn.floor=6}] gn.part 1
scoreboard players set @a[scores={gn.floor=6}] gn.done 0
scoreboard players set @a[scores={gn.floor=6}] gn.cp 0
scoreboard players set @a[scores={gn.floor=6}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=6}] 0.5 304 12.5 180 0
effect give @a[scores={gn.floor=6}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=6}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=6}] times 5 50 5
title @a[scores={gn.floor=6}] subtitle {"translate": "gnomon.rule6", "color": "yellow"}
title @a[scores={gn.floor=6}] title {"translate": "gnomon.floor6", "color": "gold"}
tellraw @a[scores={gn.floor=6}] {"translate": "gnomon.rule6", "color": "yellow"}
execute as @a[scores={gn.floor=6}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f6 players @a[scores={gn.floor=6}]
bossbar set gnomon:f6 visible true
bossbar set gnomon:f6 name {"translate": "gnomon.floor6"}
