scoreboard players add @s gn.fall 1
tp @s 0.5 406 14.5 180 0
execute if score @s gn.fall matches 1 run title @s actionbar {"translate": "gnomon.fall1", "color": "yellow"}
execute if score @s gn.fall matches 2 run title @s actionbar {"translate": "gnomon.fall2", "color": "red"}
execute if score @s gn.fall matches 3.. run function gnomon:f8/out
