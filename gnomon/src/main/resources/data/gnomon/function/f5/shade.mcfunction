summon zombie ~ ~ ~ {Tags:["gn.e5","gn.mob5","gn.new"],PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",attributes:[{id:"minecraft:generic.max_health",base:14d},{id:"minecraft:generic.movement_speed",base:0.25d},{id:"minecraft:generic.attack_damage",base:3d},{id:"minecraft:generic.follow_range",base:48d},{id:"minecraft:zombie.spawn_reinforcements",base:0d}],Health:14f,ArmorItems:[{},{},{},{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310022}}],ArmorDropChances:[0f,0f,0f,0f],HandDropChances:[0f,0f],CustomName:'{"translate": "gnomon.mob.shade"}'}
spreadplayers 0.5 0.5 3 16 under 263 false @e[tag=gn.new]
execute at @e[tag=gn.new] run particle minecraft:large_smoke ~ ~1 ~ 0.3 0.6 0.3 0.02 20
tag @e[tag=gn.new] remove gn.new
