scoreboard players add #hp9 gn.v 3
execute if score #hp9 gn.v > #mx9 gn.v run scoreboard players operation #hp9 gn.v = #mx9 gn.v
execute store result entity @s Health float 1 run scoreboard players get #hp9 gn.v
