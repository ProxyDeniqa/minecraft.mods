tp @e[type=item_display,tag=gn.body7,limit=1] ~ ~1.32 ~ ~ 0
execute rotated ~ 0 run tp @e[type=item_display,tag=gn.halo7,limit=1] ^ ^1.88 ^-0.5 ~ 0
execute store result score #hp7 gn.v run data get entity @s Health
execute if entity @s[nbt={HurtTime:9s}] run function gnomon:lib/hurt
execute positioned 0.5 352 0.5 unless entity @s[distance=..24] run tp @s 0.5 352 0.5
execute if entity @s[y=352,dy=12] unless entity @s[x=-28,z=-28,dx=56,dz=44] run tp @s 0.5 352 0.5
execute if score #stun7 gn.v matches 1.. run return run function gnomon:f7/stunned
execute if score #sh7 gn.v matches 1 run return run function gnomon:f7/shield
execute if score #dash7 gn.v matches 1.. run return run function gnomon:f7/dashing
scoreboard players remove #cd7 gn.v 1
execute if score #cd7 gn.v matches ..0 run function gnomon:f7/cast
