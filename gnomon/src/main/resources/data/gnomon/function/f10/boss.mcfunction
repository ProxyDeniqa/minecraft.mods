tp @e[type=item_display,tag=gn.body10,limit=1] ~ ~2.0 ~ ~ 0
execute rotated ~ 0 run tp @e[type=item_display,tag=gn.halo10,limit=1] ^ ^2.94 ^-0.5 ~ 0
execute store result score #hp10 gn.v run data get entity @s Health
execute if entity @s[nbt={HurtTime:9s}] run function gnomon:lib/hurt
execute positioned 0.5 496 0.5 unless entity @s[distance=..24] run tp @s 0.5 496 0.5
execute if entity @s[y=496,dy=12] unless entity @s[x=-28,z=-28,dx=56,dz=44] run tp @s 0.5 496 0.5
execute if score #stun10 gn.v matches 1.. run return run function gnomon:f10/stunned
execute if score #sh10 gn.v matches 1 run return run function gnomon:f10/shield
execute if score #dash10 gn.v matches 1.. run return run function gnomon:f10/dashing
scoreboard players operation #lim gn.v = #mx10 gn.v
scoreboard players set #pc gn.v 66
scoreboard players operation #lim gn.v *= #pc gn.v
scoreboard players operation #lim gn.v /= #c100 gn.v
execute if score #ph10 gn.v matches 1 if score #hp10 gn.v <= #lim gn.v run function gnomon:f10/phase2
scoreboard players operation #lim gn.v = #mx10 gn.v
scoreboard players set #pc gn.v 33
scoreboard players operation #lim gn.v *= #pc gn.v
scoreboard players operation #lim gn.v /= #c100 gn.v
execute if score #ph10 gn.v matches 2 if score #hp10 gn.v <= #lim gn.v run function gnomon:f10/phase3
scoreboard players remove #cd10 gn.v 1
execute if score #cd10 gn.v matches ..0 run function gnomon:f10/cast
