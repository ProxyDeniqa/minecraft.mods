execute if score @s gn.floor matches 0 unless entity @s[y=10,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 1 unless entity @s[y=58,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 2 unless entity @s[y=106,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 3 unless entity @s[y=154,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 4 unless entity @s[y=202,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 5 unless entity @s[y=250,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 6 unless entity @s[y=298,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 7 unless entity @s[y=346,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 8 unless entity @s[y=394,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 9 unless entity @s[y=442,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 10 unless entity @s[y=490,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 11 unless entity @s[y=538,dy=60] run function gnomon:player/resettle
execute if score @s gn.floor matches 1 if score @s gn.play matches 1 if score #s1 gn.v matches 0 run function gnomon:go/f1
execute if score @s gn.floor matches 2 if score @s gn.play matches 1 if score #s2 gn.v matches 0 run function gnomon:go/f2
execute if score @s gn.floor matches 3 if score @s gn.play matches 1 if score #s3 gn.v matches 0 run function gnomon:go/f3
execute if score @s gn.floor matches 4 if score @s gn.play matches 1 if score #s4 gn.v matches 0 run function gnomon:go/f4
execute if score @s gn.floor matches 5 if score @s gn.play matches 1 if score #s5 gn.v matches 0 run function gnomon:go/f5
execute if score @s gn.floor matches 6 if score @s gn.play matches 1 if score #s6 gn.v matches 0 run function gnomon:go/f6
execute if score @s gn.floor matches 7 if score @s gn.play matches 1 if score #s7 gn.v matches 0 run function gnomon:go/f7
execute if score @s gn.floor matches 8 if score @s gn.play matches 1 if score #s8 gn.v matches 0 run function gnomon:go/f8
execute if score @s gn.floor matches 9 if score @s gn.play matches 1 if score #s9 gn.v matches 0 run function gnomon:go/f9
execute if score @s gn.floor matches 10 if score @s gn.play matches 1 if score #s10 gn.v matches 0 run function gnomon:go/f10
execute if score @s gn.floor matches 2 run kill @e[type=ender_pearl,distance=..60]
execute if score @s gn.floor matches 8 run kill @e[type=ender_pearl,distance=..60]
