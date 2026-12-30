summon zombie ~ ~ ~ {Tags:["gn.e1","gn.mob1","gn.new"],PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",attributes:[{id:"minecraft:generic.max_health",base:20d},{id:"minecraft:generic.movement_speed",base:0.27d},{id:"minecraft:generic.attack_damage",base:4d},{id:"minecraft:generic.follow_range",base:48d},{id:"minecraft:zombie.spawn_reinforcements",base:0d}],Health:20f,ArmorItems:[{},{},{},{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310022}}],ArmorDropChances:[0f,0f,0f,0f],HandDropChances:[0f,0f],CustomName:'{"translate": "gnomon.mob.shade"}'}
summon zombie ~ ~ ~ {Tags:["gn.e1","gn.mob1","gn.new"],PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",attributes:[{id:"minecraft:generic.max_health",base:20d},{id:"minecraft:generic.movement_speed",base:0.27d},{id:"minecraft:generic.attack_damage",base:4d},{id:"minecraft:generic.follow_range",base:48d},{id:"minecraft:zombie.spawn_reinforcements",base:0d}],Health:20f,ArmorItems:[{},{},{},{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310022}}],ArmorDropChances:[0f,0f,0f,0f],HandDropChances:[0f,0f],CustomName:'{"translate": "gnomon.mob.shade"}'}
summon zombie ~ ~ ~ {Tags:["gn.e1","gn.mob1","gn.new"],PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",attributes:[{id:"minecraft:generic.max_health",base:20d},{id:"minecraft:generic.movement_speed",base:0.27d},{id:"minecraft:generic.attack_damage",base:4d},{id:"minecraft:generic.follow_range",base:48d},{id:"minecraft:zombie.spawn_reinforcements",base:0d}],Health:20f,ArmorItems:[{},{},{},{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310022}}],ArmorDropChances:[0f,0f,0f,0f],HandDropChances:[0f,0f],CustomName:'{"translate": "gnomon.mob.shade"}'}
summon skeleton ~ ~ ~ {Tags:["gn.e1","gn.mob1","gn.new"],PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",attributes:[{id:"minecraft:generic.max_health",base:16d},{id:"minecraft:generic.movement_speed",base:0.25d},{id:"minecraft:generic.follow_range",base:48d}],Health:16f,HandItems:[{id:"minecraft:bow",count:1},{}],ArmorItems:[{},{},{},{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310022}}],ArmorDropChances:[0f,0f,0f,0f],HandDropChances:[0f,0f],CustomName:'{"translate": "gnomon.mob.archer"}'}
execute if score #n1 gn.v matches 1.. run function gnomon:f1/z
execute if score #n1 gn.v matches 2.. run function gnomon:f1/z
execute if score #n1 gn.v matches 3.. run function gnomon:f1/z
execute if score #n1 gn.v matches 4.. run function gnomon:f1/z
execute if score #n1 gn.v matches 1.. run function gnomon:f1/s
execute if score #n1 gn.v matches 2.. run function gnomon:f1/s
execute if score #n1 gn.v matches 3.. run function gnomon:f1/s
execute if score #n1 gn.v matches 4.. run function gnomon:f1/s
spreadplayers 0.5 0.5 3 15 under 71 false @e[tag=gn.new]
execute at @e[tag=gn.new] run particle minecraft:large_smoke ~ ~1 ~ 0.3 0.6 0.3 0.02 20
tag @e[tag=gn.new] remove gn.new
title @a[scores={gn.floor=1,gn.play=1}] actionbar {"translate": "gnomon.wave2", "color": "gold"}
execute as @a[scores={gn.floor=1,gn.play=1}] at @s run playsound minecraft:entity.wither.ambient hostile @s ~ ~ ~ 0.4 1.6
