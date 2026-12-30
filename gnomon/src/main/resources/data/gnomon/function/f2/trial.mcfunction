execute store result bossbar gnomon:f2 value run scoreboard players get #t2 gn.v
scoreboard players operation #m gn.v = #t2 gn.v
scoreboard players operation #m gn.v %= #c20 gn.v
execute if score #m gn.v matches 0 run effect give @a[scores={gn.floor=2,gn.play=1}] minecraft:resistance 2 4 true
execute as @a[scores={gn.floor=2,gn.play=1,gn.cp=0}] positioned -4.5 123 -10.5 if entity @s[distance=..2] at @s run function gnomon:f2/cp
execute as @a[scores={gn.floor=2,gn.play=1,gn.cp=1}] positioned 8.5 134 9.5 if entity @s[distance=..2] at @s run function gnomon:f2/cp
execute as @a[scores={gn.floor=2,gn.play=1,gn.cp=2}] positioned -9.5 145 -5.5 if entity @s[distance=..2] at @s run function gnomon:f2/cp
execute as @a[scores={gn.floor=2,gn.play=1,gn.cp=1}] at @s if entity @s[y=102,dy=17] run tp @s -4.5 123 -10.5
execute as @a[scores={gn.floor=2,gn.play=1,gn.cp=2}] at @s if entity @s[y=113,dy=17] run tp @s 8.5 134 9.5
execute if score #t2 gn.v matches 4800.. run return run function gnomon:f2/end
