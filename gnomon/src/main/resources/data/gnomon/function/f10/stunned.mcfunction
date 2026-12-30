scoreboard players remove #stun10 gn.v 1
particle minecraft:crit ~ ~2.4 ~ 0.4 0.1 0.4 0.1 2
execute if score #stun10 gn.v matches 0 run data merge entity @s {NoAI:0b}
