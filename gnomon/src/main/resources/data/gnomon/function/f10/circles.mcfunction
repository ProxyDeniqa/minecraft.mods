execute at @a[scores={gn.floor=10,gn.play=1}] positioned ~ 496.04 ~ run summon item_display ~ ~ ~ {Tags:["gn.e10","gn.circ","gn.new"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310023}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2f,2f,2f]}}
tag @e[tag=gn.new] remove gn.new
scoreboard players set #volley10 gn.v 2
playsound minecraft:block.beacon.ambient hostile @a[distance=..60] ~ ~ ~ 2 2
