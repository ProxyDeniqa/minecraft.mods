tag @a remove gn.safe
execute if score #h gn.v matches 0 positioned 0.5 160 -10.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 1 positioned 5.5 160 -9.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 2 positioned 10.5 160 -5.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 3 positioned 11.5 160 0.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 4 positioned 10.5 160 5.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 5 positioned 5.5 160 10.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 6 positioned 0.5 160 11.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 7 positioned -5.5 160 10.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 8 positioned -9.5 160 6.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 9 positioned -10.5 160 0.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 10 positioned -9.5 160 -5.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 11 positioned -5.5 160 -9.5 run tag @a[distance=..3.4] add gn.safe
execute if score #h gn.v matches 0 positioned 0.5 160 -10.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 1 positioned 5.5 160 -9.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 2 positioned 10.5 160 -5.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 3 positioned 11.5 160 0.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 4 positioned 10.5 160 5.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 5 positioned 5.5 160 10.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 6 positioned 0.5 160 11.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 7 positioned -5.5 160 10.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 8 positioned -9.5 160 6.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 9 positioned -10.5 160 0.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 10 positioned -9.5 160 -5.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute if score #h gn.v matches 11 positioned -5.5 160 -9.5 run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60
execute as @a[scores={gn.floor=3,gn.play=1},tag=!gn.safe] at @s run function gnomon:f3/miss
execute as @a[scores={gn.floor=3,gn.play=1}] at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.5
function gnomon:f3/round
