execute if score #s1 gn.v matches 1.. run return run tellraw @s {"translate": "gnomon.busy", "color": "red"}
execute store result score #dif gn.v run difficulty
execute if score #dif gn.v matches 0 run return run tellraw @s {"translate": "gnomon.peace", "color": "red"}
function gnomon:f1/start
