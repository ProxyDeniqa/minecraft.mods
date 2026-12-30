scoreboard players set #dash10 gn.v 22
data merge entity @s {NoAI:1b}
execute facing entity @a[scores={gn.floor=10,gn.play=1},sort=nearest,limit=1] feet rotated ~ 0 run tp @s ~ ~ ~ ~ 0
particle minecraft:crit ~ ~1 ~ 0.5 0.8 0.5 0.2 40
playsound minecraft:entity.breeze.inhale hostile @a[distance=..60] ~ ~ ~ 2 1
