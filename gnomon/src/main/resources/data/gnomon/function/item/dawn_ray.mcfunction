particle minecraft:dust{color:[1.0,0.6,0.4],scale:1.3} ~ ~ ~ 0.05 0.05 0.05 0 2 force
execute positioned ~ ~-0.9 ~ as @e[distance=..1.5,type=!#gnomon:immune] run damage @s 10 minecraft:indirect_magic by @a[tag=gn.caster,limit=1]
scoreboard players remove #ray gn.v 1
execute if score #ray gn.v matches 1.. positioned ^ ^ ^0.5 if block ~ ~ ~ #gnomon:open run function gnomon:item/dawn_ray
