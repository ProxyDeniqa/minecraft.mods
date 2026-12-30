execute as @a unless score @s gn.got matches 1 at @s if dimension minecraft:overworld if predicate gnomon:star_night run function gnomon:player/chosen
execute as @a[scores={gn.fate=1}] run attribute @s minecraft:generic.max_health modifier add gnomon:heir 4 add_value
execute as @a[scores={gn.fate=2}] run attribute @s minecraft:generic.movement_speed modifier add gnomon:free 0.1 add_multiplied_base
execute as @a if items entity @s armor.head minecraft:golden_helmet[minecraft:custom_data~{gnomon:"crown"}] run function gnomon:item/crown
