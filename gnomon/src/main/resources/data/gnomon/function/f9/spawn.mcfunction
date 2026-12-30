summon zombie ~ ~ ~ {Tags:["gn.e9","gn.boss9"],Silent:1b,PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",active_effects:[{id:"minecraft:invisibility",amplifier:0b,duration:-1,show_particles:0b}],attributes:[{id:"minecraft:generic.max_health",base:200d},{id:"minecraft:generic.movement_speed",base:0.27d},{id:"minecraft:generic.attack_damage",base:8d},{id:"minecraft:generic.follow_range",base:64d},{id:"minecraft:generic.knockback_resistance",base:0.8d},{id:"minecraft:zombie.spawn_reinforcements",base:0d},{id:"minecraft:generic.scale",base:1.15d}],CustomName:'{"translate": "gnomon.boss9", "color": "gold"}'}
summon item_display ~ ~ ~ {Tags:["gn.e9","gn.body9"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310008}},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.85f,0.85f,0.85f]},teleport_duration:2}
summon item_display ~ ~ ~ {Tags:["gn.e9","gn.halo9"],item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":7310011}},brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.64f,0.64f,0.64f]},teleport_duration:2}
scoreboard players set #hp9 gn.v 200
execute if score #n9 gn.v matches 2.. run scoreboard players add #hp9 gn.v 110
execute if score #n9 gn.v matches 3.. run scoreboard players add #hp9 gn.v 110
execute if score #n9 gn.v matches 4.. run scoreboard players add #hp9 gn.v 110
execute if score #n9 gn.v matches 5.. run scoreboard players add #hp9 gn.v 110
scoreboard players operation #mx9 gn.v = #hp9 gn.v
execute store result storage gnomon:tmp hp int 1 run scoreboard players get #hp9 gn.v
execute as @e[type=zombie,tag=gn.boss9,limit=1] run function gnomon:lib/sethp with storage gnomon:tmp
execute store result bossbar gnomon:f9 max run scoreboard players get #mx9 gn.v
bossbar set gnomon:f9 name {"translate": "gnomon.boss9", "color": "gold"}
tellraw @a[scores={gn.floor=9}] {"translate": "gnomon.say9", "color": "gold"}
particle minecraft:flash ~ ~1 ~
playsound minecraft:item.trident.thunder hostile @a[distance=..60] ~ ~ ~ 2 1.2
scoreboard players set #cd9 gn.v 60
scoreboard players set #sh9 gn.v 0
scoreboard players set #stun9 gn.v 0
scoreboard players set #dash9 gn.v 0
scoreboard players set #ph9 gn.v 1
