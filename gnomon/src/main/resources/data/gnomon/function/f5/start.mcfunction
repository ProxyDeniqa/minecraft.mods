scoreboard players set #s5 gn.v 1
scoreboard players set #t5 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e5]
scoreboard players set @a[scores={gn.floor=5}] gn.play 1
scoreboard players set @a[scores={gn.floor=5}] gn.part 1
scoreboard players set @a[scores={gn.floor=5}] gn.done 0
scoreboard players set @a[scores={gn.floor=5}] gn.cp 0
scoreboard players set @a[scores={gn.floor=5}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=5}] 0.5 256 12.5 180 0
effect give @a[scores={gn.floor=5}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=5}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=5}] times 5 50 5
title @a[scores={gn.floor=5}] subtitle {"translate": "gnomon.rule5", "color": "yellow"}
title @a[scores={gn.floor=5}] title {"translate": "gnomon.floor5", "color": "gold"}
tellraw @a[scores={gn.floor=5}] {"translate": "gnomon.rule5", "color": "yellow"}
execute as @a[scores={gn.floor=5}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f5 players @a[scores={gn.floor=5}]
bossbar set gnomon:f5 visible true
bossbar set gnomon:f5 name {"translate": "gnomon.floor5"}
