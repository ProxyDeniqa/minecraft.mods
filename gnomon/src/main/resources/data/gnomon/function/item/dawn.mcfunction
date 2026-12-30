scoreboard players set @s gn.cd 60
tag @s add gn.caster
scoreboard players set #ray gn.v 48
playsound minecraft:entity.blaze.shoot player @a ~ ~ ~ 0.7 1.6
execute anchored eyes positioned ^ ^ ^1 run function gnomon:item/dawn_ray
tag @s remove gn.caster
