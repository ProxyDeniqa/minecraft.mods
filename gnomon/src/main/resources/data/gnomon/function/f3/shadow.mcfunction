summon item_display ~ ~ ~ {Tags:["gn.e3","gn.dial","gn.shadow","gn.new"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310025}},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[3f,1f,8.6f]}}
execute as @e[tag=gn.new] run tp @s ~ ~ ~ ~ 0
tag @e[tag=gn.new] remove gn.new
