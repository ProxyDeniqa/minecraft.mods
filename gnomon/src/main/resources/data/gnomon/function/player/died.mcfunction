scoreboard players set @s gn.die 0
execute unless score @s gn.in matches 1 run return 0
scoreboard players set @s gn.play 0
execute if score @s gn.floor matches 1 in gnomon:tower positioned -28 61 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 64 24.5
execute if score @s gn.floor matches 2 in gnomon:tower positioned -28 109 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 112 24.5
execute if score @s gn.floor matches 3 in gnomon:tower positioned -28 157 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 160 24.5
execute if score @s gn.floor matches 4 in gnomon:tower positioned -28 205 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 208 24.5
execute if score @s gn.floor matches 5 in gnomon:tower positioned -28 253 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 256 24.5
execute if score @s gn.floor matches 6 in gnomon:tower positioned -28 301 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 304 24.5
execute if score @s gn.floor matches 7 in gnomon:tower positioned -28 349 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 352 24.5
execute if score @s gn.floor matches 8 in gnomon:tower positioned -28 397 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 400 24.5
execute if score @s gn.floor matches 9 in gnomon:tower positioned -28 445 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 448 24.5
execute if score @s gn.floor matches 10 in gnomon:tower positioned -28 493 -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 496 24.5
tellraw @s {"translate": "gnomon.died", "color": "gray"}
