scoreboard players add #hp10 gn.v 3
execute if score #hp10 gn.v > #mx10 gn.v run scoreboard players operation #hp10 gn.v = #mx10 gn.v
execute store result entity @s Health float 1 run scoreboard players get #hp10 gn.v
