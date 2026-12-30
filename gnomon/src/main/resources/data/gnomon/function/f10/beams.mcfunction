execute positioned 0.5 497 0.5 run summon item_display ~ ~ ~ {Tags:["gn.e10","gn.beam","gn.new","gn.r0"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310026}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1f,1f,14f]},teleport_duration:2}
execute positioned 0.5 497 0.5 run summon item_display ~ ~ ~ {Tags:["gn.e10","gn.beam","gn.new","gn.r180"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310026}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1f,1f,14f]},teleport_duration:2}
execute as @e[tag=gn.new,tag=gn.r0] at @s run tp @s ~ ~ ~ 45 0
execute as @e[tag=gn.new,tag=gn.r180] at @s run tp @s ~ ~ ~ 225 0
tag @e[tag=gn.new] remove gn.new
playsound minecraft:block.beacon.activate hostile @a[distance=..60] ~ ~ ~ 2 0.7
