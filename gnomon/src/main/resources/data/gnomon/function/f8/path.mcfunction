execute store result score #p0 gn.v run random value 0..4
scoreboard players operation #p1 gn.v = #p0 gn.v
execute store result score #x gn.v run random value -1..1
scoreboard players operation #p1 gn.v += #x gn.v
execute if score #p1 gn.v matches ..-1 run scoreboard players set #p1 gn.v 1
execute if score #p1 gn.v matches 5.. run scoreboard players set #p1 gn.v 3
scoreboard players operation #p2 gn.v = #p1 gn.v
execute store result score #x gn.v run random value -1..1
scoreboard players operation #p2 gn.v += #x gn.v
execute if score #p2 gn.v matches ..-1 run scoreboard players set #p2 gn.v 1
execute if score #p2 gn.v matches 5.. run scoreboard players set #p2 gn.v 3
scoreboard players operation #p3 gn.v = #p2 gn.v
execute store result score #x gn.v run random value -1..1
scoreboard players operation #p3 gn.v += #x gn.v
execute if score #p3 gn.v matches ..-1 run scoreboard players set #p3 gn.v 1
execute if score #p3 gn.v matches 5.. run scoreboard players set #p3 gn.v 3
scoreboard players operation #p4 gn.v = #p3 gn.v
execute store result score #x gn.v run random value -1..1
scoreboard players operation #p4 gn.v += #x gn.v
execute if score #p4 gn.v matches ..-1 run scoreboard players set #p4 gn.v 1
execute if score #p4 gn.v matches 5.. run scoreboard players set #p4 gn.v 3
scoreboard players operation #p5 gn.v = #p4 gn.v
execute store result score #x gn.v run random value -1..1
scoreboard players operation #p5 gn.v += #x gn.v
execute if score #p5 gn.v matches ..-1 run scoreboard players set #p5 gn.v 1
execute if score #p5 gn.v matches 5.. run scoreboard players set #p5 gn.v 3
scoreboard players operation #p6 gn.v = #p5 gn.v
execute store result score #x gn.v run random value -1..1
scoreboard players operation #p6 gn.v += #x gn.v
execute if score #p6 gn.v matches ..-1 run scoreboard players set #p6 gn.v 1
execute if score #p6 gn.v matches 5.. run scoreboard players set #p6 gn.v 3
scoreboard players operation #p7 gn.v = #p6 gn.v
execute store result score #x gn.v run random value -1..1
scoreboard players operation #p7 gn.v += #x gn.v
execute if score #p7 gn.v matches ..-1 run scoreboard players set #p7 gn.v 1
execute if score #p7 gn.v matches 5.. run scoreboard players set #p7 gn.v 3
