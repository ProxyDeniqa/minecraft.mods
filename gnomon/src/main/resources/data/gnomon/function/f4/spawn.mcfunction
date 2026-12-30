summon zombie ~ ~ ~ {Tags:["gn.e4","gn.boss4"],Silent:1b,PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",active_effects:[{id:"minecraft:invisibility",amplifier:0b,duration:-1,show_particles:0b}],attributes:[{id:"minecraft:generic.max_health",base:110d},{id:"minecraft:generic.movement_speed",base:0.29d},{id:"minecraft:generic.attack_damage",base:6d},{id:"minecraft:generic.follow_range",base:64d},{id:"minecraft:generic.knockback_resistance",base:0.8d},{id:"minecraft:zombie.spawn_reinforcements",base:0d},{id:"minecraft:generic.scale",base:1.15d}],CustomName:'{"translate": "gnomon.boss4", "color": "gold"}'}
summon item_display ~ ~ ~ {Tags:["gn.e4","gn.body4"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310006}},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.8f,0.8f,0.8f]},teleport_duration:2}
summon item_display ~ ~ ~ {Tags:["gn.e4","gn.halo4"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310011}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.6f,0.6f,0.6f]},teleport_duration:2}
scoreboard players set #hp4 gn.v 110
execute if score #n4 gn.v matches 2.. run scoreboard players add #hp4 gn.v 70
execute if score #n4 gn.v matches 3.. run scoreboard players add #hp4 gn.v 70
execute if score #n4 gn.v matches 4.. run scoreboard players add #hp4 gn.v 70
execute if score #n4 gn.v matches 5.. run scoreboard players add #hp4 gn.v 70
scoreboard players operation #mx4 gn.v = #hp4 gn.v
execute store result storage gnomon:tmp hp int 1 run scoreboard players get #hp4 gn.v
execute as @e[type=zombie,tag=gn.boss4,limit=1] run function gnomon:lib/sethp with storage gnomon:tmp
execute store result bossbar gnomon:f4 max run scoreboard players get #mx4 gn.v
bossbar set gnomon:f4 name {"translate": "gnomon.boss4", "color": "gold"}
tellraw @a[scores={gn.floor=4}] {"translate": "gnomon.say4", "color": "gold"}
particle minecraft:flash ~ ~1 ~
playsound minecraft:item.trident.thunder hostile @a[distance=..60] ~ ~ ~ 2 1.2
scoreboard players set #cd4 gn.v 60
scoreboard players set #sh4 gn.v 0
scoreboard players set #stun4 gn.v 0
scoreboard players set #dash4 gn.v 0
scoreboard players set #ph4 gn.v 1
