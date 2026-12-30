execute unless score @s gn.in matches 1 run return run function gnomon:player/request
execute if score @s gn.play matches 1 run return 0
execute if predicate gnomon:sneaking run return run function gnomon:player/leave
tellraw @s {"translate": "gnomon.leavehint", "color": "gray"}
