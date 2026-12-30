scoreboard players set @s gn.cd 240
tag @s add gn.caster
particle minecraft:flash ~ ~1 ~
particle minecraft:end_rod ~ ~0.5 ~ 2.5 0.4 2.5 0.15 120
playsound minecraft:item.trident.thunder player @a ~ ~ ~ 0.5 1.8
execute as @e[distance=..6,type=!#gnomon:immune] run damage @s 14 minecraft:indirect_magic by @a[tag=gn.caster,limit=1]
effect give @s minecraft:instant_health 1 0 true
effect give @s minecraft:regeneration 5 1 true
tag @s remove gn.caster
