scoreboard players set #s10 gn.v 1
scoreboard players set #t10 gn.v 0
execute in gnomon:tower run kill @e[tag=gn.e10]
scoreboard players set @a[scores={gn.floor=10}] gn.play 1
scoreboard players set @a[scores={gn.floor=10}] gn.part 1
scoreboard players set @a[scores={gn.floor=10}] gn.done 0
scoreboard players set @a[scores={gn.floor=10}] gn.cp 0
scoreboard players set @a[scores={gn.floor=10}] gn.fall 0
execute in gnomon:tower run tp @a[scores={gn.floor=10}] 0.5 496 12.5 180 0
effect give @a[scores={gn.floor=10}] minecraft:instant_health 1 3 true
effect give @a[scores={gn.floor=10}] minecraft:saturation 2 3 true
title @a[scores={gn.floor=10}] times 5 50 5
title @a[scores={gn.floor=10}] subtitle {"translate": "gnomon.rule10", "color": "yellow"}
title @a[scores={gn.floor=10}] title {"translate": "gnomon.floor10", "color": "gold"}
tellraw @a[scores={gn.floor=10}] {"translate": "gnomon.rule10", "color": "yellow"}
execute as @a[scores={gn.floor=10}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6
bossbar set gnomon:f10 players @a[scores={gn.floor=10}]
bossbar set gnomon:f10 visible true
bossbar set gnomon:f10 name {"translate": "gnomon.floor10"}
