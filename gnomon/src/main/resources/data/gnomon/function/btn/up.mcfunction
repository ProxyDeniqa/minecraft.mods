execute if score @s gn.play matches 1 run return 0
scoreboard players operation @s gn.to = @s gn.best
scoreboard players add @s gn.to 1
scoreboard players operation @s gn.tmp = @s gn.floor
scoreboard players add @s gn.tmp 1
execute unless score @s gn.floor matches 0 run scoreboard players operation @s gn.to < @s gn.tmp
execute if score @s gn.to <= @s gn.floor run return run tellraw @s {"translate": "gnomon.locked", "color": "red"}
function gnomon:go/any
