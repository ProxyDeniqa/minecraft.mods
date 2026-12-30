summon zombie ~ ~ ~ {Tags:["gn.e7","gn.boss7"],Silent:1b,PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",active_effects:[{id:"minecraft:invisibility",amplifier:0b,duration:-1,show_particles:0b}],attributes:[{id:"minecraft:generic.max_health",base:160d},{id:"minecraft:generic.movement_speed",base:0.31d},{id:"minecraft:generic.attack_damage",base:7d},{id:"minecraft:generic.follow_range",base:64d},{id:"minecraft:generic.knockback_resistance",base:0.8d},{id:"minecraft:zombie.spawn_reinforcements",base:0d},{id:"minecraft:generic.scale",base:1.15d}],CustomName:'{"translate": "gnomon.boss7", "color": "gold"}'}
summon item_display ~ ~ ~ {Tags:["gn.e7","gn.body7"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310007}},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.8f,0.8f,0.8f]},teleport_duration:2}
summon item_display ~ ~ ~ {Tags:["gn.e7","gn.halo7"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310011}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.6f,0.6f,0.6f]},teleport_duration:2}
scoreboard players set #hp7 gn.v 160
execute if score #n7 gn.v matches 2.. run scoreboard players add #hp7 gn.v 90
execute if score #n7 gn.v matches 3.. run scoreboard players add #hp7 gn.v 90
execute if score #n7 gn.v matches 4.. run scoreboard players add #hp7 gn.v 90
execute if score #n7 gn.v matches 5.. run scoreboard players add #hp7 gn.v 90
scoreboard players operation #mx7 gn.v = #hp7 gn.v
execute store result storage gnomon:tmp hp int 1 run scoreboard players get #hp7 gn.v
execute as @e[type=zombie,tag=gn.boss7,limit=1] run function gnomon:lib/sethp with storage gnomon:tmp
execute store result bossbar gnomon:f7 max run scoreboard players get #mx7 gn.v
bossbar set gnomon:f7 name {"translate": "gnomon.boss7", "color": "gold"}
tellraw @a[scores={gn.floor=7}] {"translate": "gnomon.say7", "color": "gold"}
particle minecraft:flash ~ ~1 ~
playsound minecraft:item.trident.thunder hostile @a[distance=..60] ~ ~ ~ 2 1.2
scoreboard players set #cd7 gn.v 60
scoreboard players set #sh7 gn.v 0
scoreboard players set #stun7 gn.v 0
scoreboard players set #dash7 gn.v 0
scoreboard players set #ph7 gn.v 1
