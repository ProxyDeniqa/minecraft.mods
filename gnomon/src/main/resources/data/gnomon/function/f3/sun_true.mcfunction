summon item_display ~ ~ ~ {Tags:["gn.e3","gn.dial","gn.new"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310014}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2.2f,2.2f,2.2f]}}
execute as @e[tag=gn.new] run tp @s ~ ~ ~ ~ 20
tag @e[tag=gn.new] remove gn.new
