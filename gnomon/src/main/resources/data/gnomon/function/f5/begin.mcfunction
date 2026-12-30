scoreboard players set #s5 gn.v 2
scoreboard players set #t5 gn.v 0
execute store result score #n5 gn.v if entity @a[scores={gn.floor=5,gn.play=1}]
scoreboard players set #hp5 gn.v 100
bossbar set gnomon:f5 max 100
execute positioned 0.5 257.5 0.5 run summon item_display ~ ~ ~ {Tags:["gn.e5","gn.lamp"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310021}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1f,1f,1f]}}
