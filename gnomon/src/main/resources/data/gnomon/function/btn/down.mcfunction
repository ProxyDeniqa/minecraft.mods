execute if score @s gn.play matches 1 run return 0
scoreboard players operation @s gn.to = @s gn.floor
scoreboard players remove @s gn.to 1
function gnomon:go/any
