particle minecraft:end_rod ~ ~1.5 ~ 0.9 1.2 0.9 0.01 4
execute as @e[type=interaction,tag=gn.prism10] if data entity @s attack at @s run function gnomon:lib/shatter
execute if score #m20 gn.v matches 0 if score #hp10 gn.v < #mx10 gn.v run function gnomon:f10/regen
execute if score #m20 gn.v matches 10 at @a[scores={gn.floor=10,gn.play=1},sort=random,limit=1] positioned ~ 496.04 ~ run summon item_display ~ ~ ~ {Tags:["gn.e10","gn.circ","gn.new"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310023}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2f,2f,2f]}}
tag @e[tag=gn.new] remove gn.new
execute unless entity @e[type=interaction,tag=gn.prism10] run function gnomon:f10/unshield
