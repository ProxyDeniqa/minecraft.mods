scoreboard players remove #dash10 gn.v 1
execute if score #dash10 gn.v matches 1..11 rotated ~ 0 if block ^ ^ ^1.2 #gnomon:open if block ^ ^1 ^1.2 #gnomon:open run tp @s ^ ^ ^0.95 ~ 0
execute if score #dash10 gn.v matches 1..11 run particle minecraft:flame ~ ~0.6 ~ 0.3 0.4 0.3 0.02 8
execute if score #dash10 gn.v matches 1..11 as @a[distance=..1.9,scores={gn.play=1}] run damage @s 10 minecraft:mob_attack by @e[type=zombie,tag=gn.boss10,limit=1]
execute if score #dash10 gn.v matches 0 run data merge entity @s {NoAI:0b}
