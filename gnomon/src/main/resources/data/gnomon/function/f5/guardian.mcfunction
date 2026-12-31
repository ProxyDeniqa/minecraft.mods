scoreboard players set #s5 gn.v 3
scoreboard players set #t5 gn.v 0
scoreboard players set #g5 gn.v 0
kill @e[tag=gn.e5]
bossbar set gnomon:f5 visible false
effect give @a[scores={gn.floor=5,gn.play=1}] minecraft:instant_health 1 3 true
effect clear @a[scores={gn.floor=5,gn.play=1}] minecraft:darkness
execute as @a[scores={gn.floor=5,gn.play=1}] at @s run playsound minecraft:block.end_portal.spawn master @s ~ ~ ~ 0.6 0.7
