scoreboard players set #s3 gn.v 3
scoreboard players set #t3 gn.v 0
scoreboard players set #g3 gn.v 0
kill @e[tag=gn.e3]
bossbar set gnomon:f3 visible false
effect give @a[scores={gn.floor=3,gn.play=1}] minecraft:instant_health 1 3 true
effect clear @a[scores={gn.floor=3,gn.play=1}] minecraft:darkness
execute as @a[scores={gn.floor=3,gn.play=1}] at @s run playsound minecraft:block.end_portal.spawn master @s ~ ~ ~ 0.6 0.7
