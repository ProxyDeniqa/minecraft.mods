scoreboard players set #s9 gn.v 1
scoreboard players set #t9 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e9]
scoreboard players set @a[scores={gn.floor=9}] gn.play 1
scoreboard players set @a[scores={gn.floor=9}] gn.part 1
scoreboard players set @a[scores={gn.floor=9}] gn.done 0
scoreboard players set @a[scores={gn.floor=9}] gn.cp 0
scoreboard players set @a[scores={gn.floor=9}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=9}] 0.5 448 12.5 180 0
effect give @a[scores={gn.floor=9}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=9}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=9}] times 5 50 5
title @a[scores={gn.floor=9}] subtitle {"translate": "gnomon.rule9", "color": "yellow"}
title @a[scores={gn.floor=9}] title {"translate": "gnomon.floor9", "color": "gold"}
tellraw @a[scores={gn.floor=9}] {"translate": "gnomon.rule9", "color": "yellow"}
execute as @a[scores={gn.floor=9}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f9 players @a[scores={gn.floor=9}]
bossbar set gnomon:f9 visible true
bossbar set gnomon:f9 name {"translate": "gnomon.floor9"}
