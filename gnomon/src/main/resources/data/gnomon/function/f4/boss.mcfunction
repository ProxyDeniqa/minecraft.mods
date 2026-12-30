tp @e[type=item_display,tag=gn.body4,limit=1] ~ ~1.32 ~ ~ 0
execute rotated ~ 0 run tp @e[type=item_display,tag=gn.halo4,limit=1] ^ ^1.88 ^-0.5 ~ 0
execute store result score #hp4 gn.v run data get entity @s Health
execute if entity @s[nbt={HurtTime:9s}] run function gnomon:lib/hurt
execute positioned 0.5 208 0.5 unless entity @s[distance=..24] run tp @s 0.5 208 0.5
execute if entity @s[y=208,dy=12] unless entity @s[x=-28,z=-28,dx=56,dz=44] run tp @s 0.5 208 0.5
execute if score #stun4 gn.v matches 1.. run return run function gnomon:f4/stunned
execute if score #sh4 gn.v matches 1 run return run function gnomon:f4/shield
execute if score #dash4 gn.v matches 1.. run return run function gnomon:f4/dashing
scoreboard players remove #cd4 gn.v 1
execute if score #cd4 gn.v matches ..0 run function gnomon:f4/cast
