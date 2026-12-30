scoreboard players set #s2 gn.v 1
scoreboard players set #t2 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e2]
scoreboard players set @a[scores={gn.floor=2}] gn.play 1
scoreboard players set @a[scores={gn.floor=2}] gn.part 1
scoreboard players set @a[scores={gn.floor=2}] gn.done 0
scoreboard players set @a[scores={gn.floor=2}] gn.cp 0
scoreboard players set @a[scores={gn.floor=2}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=2}] 0.5 112 12.5 180 0
effect give @a[scores={gn.floor=2}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=2}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=2}] times 5 50 5
title @a[scores={gn.floor=2}] subtitle {"translate": "gnomon.rule2", "color": "yellow"}
title @a[scores={gn.floor=2}] title {"translate": "gnomon.floor2", "color": "gold"}
tellraw @a[scores={gn.floor=2}] {"translate": "gnomon.rule2", "color": "yellow"}
execute as @a[scores={gn.floor=2}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f2 players @a[scores={gn.floor=2}]
bossbar set gnomon:f2 visible true
bossbar set gnomon:f2 name {"translate": "gnomon.floor2"}
