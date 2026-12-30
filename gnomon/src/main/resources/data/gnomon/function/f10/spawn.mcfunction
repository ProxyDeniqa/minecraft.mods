summon zombie ~ ~ ~ {Tags:["gn.e10","gn.boss10"],Silent:1b,PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",active_effects:[{id:"minecraft:invisibility",amplifier:0b,duration:-1,show_particles:0b}],attributes:[{id:"minecraft:generic.max_health",base:320d},{id:"minecraft:generic.movement_speed",base:0.26d},{id:"minecraft:generic.attack_damage",base:10d},{id:"minecraft:generic.follow_range",base:64d},{id:"minecraft:generic.knockback_resistance",base:0.8d},{id:"minecraft:zombie.spawn_reinforcements",base:0d},{id:"minecraft:generic.scale",base:1.7d}],CustomName:'{"translate": "gnomon.boss10", "color": "gold"}'}
summon item_display ~ ~ ~ {Tags:["gn.e10","gn.body10"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310009}},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.25f,1.25f,1.25f]},teleport_duration:2}
summon item_display ~ ~ ~ {Tags:["gn.e10","gn.halo10"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310011}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.94f,0.94f,0.94f]},teleport_duration:2}
scoreboard players set #hp10 gn.v 320
execute if score #n10 gn.v matches 2.. run scoreboard players add #hp10 gn.v 150
execute if score #n10 gn.v matches 3.. run scoreboard players add #hp10 gn.v 150
execute if score #n10 gn.v matches 4.. run scoreboard players add #hp10 gn.v 150
execute if score #n10 gn.v matches 5.. run scoreboard players add #hp10 gn.v 150
scoreboard players operation #mx10 gn.v = #hp10 gn.v
execute store result storage gnomon:tmp hp int 1 run scoreboard players get #hp10 gn.v
execute as @e[type=zombie,tag=gn.boss10,limit=1] run function gnomon:lib/sethp with storage gnomon:tmp
execute store result bossbar gnomon:f10 max run scoreboard players get #mx10 gn.v
bossbar set gnomon:f10 name {"translate": "gnomon.boss10", "color": "gold"}
tellraw @a[scores={gn.floor=10}] {"translate": "gnomon.say10", "color": "gold"}
particle minecraft:flash ~ ~1 ~
playsound minecraft:item.trident.thunder hostile @a[distance=..60] ~ ~ ~ 2 1.2
scoreboard players set #cd10 gn.v 60
scoreboard players set #sh10 gn.v 0
scoreboard players set #stun10 gn.v 0
scoreboard players set #dash10 gn.v 0
scoreboard players set #ph10 gn.v 1
