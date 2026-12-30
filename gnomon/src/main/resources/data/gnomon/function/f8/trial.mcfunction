execute store result bossbar gnomon:f8 value run scoreboard players get #t8 gn.v
execute if score #t8 gn.v matches 110 run function gnomon:f8/hide
execute if score #t8 gn.v matches 112.. run function gnomon:f8/watch
execute as @a[scores={gn.floor=8,gn.play=1}] at @s if entity @s[y=397,dy=4] run function gnomon:f8/fell
execute as @a[scores={gn.floor=8,gn.play=1}] at @s if entity @s[x=-7,y=406,z=-20,dx=14,dy=3,dz=5] run function gnomon:f8/solo
scoreboard players operation #m gn.v = #t8 gn.v
scoreboard players operation #m gn.v %= #c20 gn.v
execute if score #m gn.v matches 0 run effect give @a[scores={gn.floor=8,gn.play=1}] minecraft:resistance 2 4 true
execute if score #t8 gn.v matches 2400.. run return run function gnomon:f8/end
