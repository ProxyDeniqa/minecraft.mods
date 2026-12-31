scoreboard players add #w3 gn.v 1
execute if score #w3 gn.v matches 8.. run return run function gnomon:f3/guardian
kill @e[tag=gn.dial]
execute store result score #h gn.v run random value 0..11
scoreboard players operation #h2 gn.v = #h gn.v
execute store result score #x gn.v run random value 2..5
scoreboard players operation #h2 gn.v += #x gn.v
scoreboard players operation #h3 gn.v = #h2 gn.v
execute store result score #x gn.v run random value 2..5
scoreboard players operation #h3 gn.v += #x gn.v
scoreboard players set #c12 gn.v 12
scoreboard players operation #h2 gn.v %= #c12 gn.v
scoreboard players operation #h3 gn.v %= #c12 gn.v
execute if score #h gn.v matches 0 run function gnomon:f3/true0
execute if score #h gn.v matches 1 run function gnomon:f3/true1
execute if score #h gn.v matches 2 run function gnomon:f3/true2
execute if score #h gn.v matches 3 run function gnomon:f3/true3
execute if score #h gn.v matches 4 run function gnomon:f3/true4
execute if score #h gn.v matches 5 run function gnomon:f3/true5
execute if score #h gn.v matches 6 run function gnomon:f3/true6
execute if score #h gn.v matches 7 run function gnomon:f3/true7
execute if score #h gn.v matches 8 run function gnomon:f3/true8
execute if score #h gn.v matches 9 run function gnomon:f3/true9
execute if score #h gn.v matches 10 run function gnomon:f3/true10
execute if score #h gn.v matches 11 run function gnomon:f3/true11
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 0 run function gnomon:f3/false0
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 1 run function gnomon:f3/false1
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 2 run function gnomon:f3/false2
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 3 run function gnomon:f3/false3
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 4 run function gnomon:f3/false4
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 5 run function gnomon:f3/false5
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 6 run function gnomon:f3/false6
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 7 run function gnomon:f3/false7
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 8 run function gnomon:f3/false8
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 9 run function gnomon:f3/false9
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 10 run function gnomon:f3/false10
execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches 11 run function gnomon:f3/false11
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 0 run function gnomon:f3/false0
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 1 run function gnomon:f3/false1
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 2 run function gnomon:f3/false2
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 3 run function gnomon:f3/false3
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 4 run function gnomon:f3/false4
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 5 run function gnomon:f3/false5
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 6 run function gnomon:f3/false6
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 7 run function gnomon:f3/false7
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 8 run function gnomon:f3/false8
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 9 run function gnomon:f3/false9
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 10 run function gnomon:f3/false10
execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches 11 run function gnomon:f3/false11
execute if score #w3 gn.v matches 6.. run kill @e[tag=gn.shadow]
scoreboard players set #t3 gn.v 0
execute if score #w3 gn.v matches 1 run scoreboard players set #d3 gn.v 150
execute if score #w3 gn.v matches 2 run scoreboard players set #d3 gn.v 140
execute if score #w3 gn.v matches 3 run scoreboard players set #d3 gn.v 130
execute if score #w3 gn.v matches 4 run scoreboard players set #d3 gn.v 120
execute if score #w3 gn.v matches 5 run scoreboard players set #d3 gn.v 110
execute if score #w3 gn.v matches 6 run scoreboard players set #d3 gn.v 110
execute if score #w3 gn.v matches 7 run scoreboard players set #d3 gn.v 100
execute store result bossbar gnomon:f3 max run scoreboard players get #d3 gn.v
execute as @a[scores={gn.floor=3,gn.play=1}] at @s run playsound minecraft:block.note_block.bell master @s ~ ~ ~ 1 0.8
execute if score #w3 gn.v matches 1 run title @a[scores={gn.floor=3,gn.play=1}] actionbar {"translate": "gnomon.hour1", "color": "gold"}
execute if score #w3 gn.v matches 2 run title @a[scores={gn.floor=3,gn.play=1}] actionbar {"translate": "gnomon.hour2", "color": "gold"}
execute if score #w3 gn.v matches 3 run title @a[scores={gn.floor=3,gn.play=1}] actionbar {"translate": "gnomon.hour3", "color": "gold"}
execute if score #w3 gn.v matches 4 run title @a[scores={gn.floor=3,gn.play=1}] actionbar {"translate": "gnomon.hour4", "color": "gold"}
execute if score #w3 gn.v matches 5 run title @a[scores={gn.floor=3,gn.play=1}] actionbar {"translate": "gnomon.hour5", "color": "gold"}
execute if score #w3 gn.v matches 6 run title @a[scores={gn.floor=3,gn.play=1}] actionbar {"translate": "gnomon.hour6", "color": "gold"}
execute if score #w3 gn.v matches 7 run title @a[scores={gn.floor=3,gn.play=1}] actionbar {"translate": "gnomon.hour7", "color": "gold"}
