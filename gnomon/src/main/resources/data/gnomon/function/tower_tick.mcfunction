execute if score #s1 gn.v matches 1.. positioned 0.5 64 0.5 run function gnomon:f1/run
execute if score #s2 gn.v matches 1.. positioned 0.5 112 0.5 run function gnomon:f2/run
execute if score #s3 gn.v matches 1.. positioned 0.5 160 0.5 run function gnomon:f3/run
execute if score #s4 gn.v matches 1.. positioned 0.5 208 0.5 run function gnomon:f4/run
execute if score #s5 gn.v matches 1.. positioned 0.5 256 0.5 run function gnomon:f5/run
execute if score #s6 gn.v matches 1.. positioned 0.5 304 0.5 run function gnomon:f6/run
execute if score #s7 gn.v matches 1.. positioned 0.5 352 0.5 run function gnomon:f7/run
execute if score #s8 gn.v matches 1.. positioned 0.5 400 0.5 run function gnomon:f8/run
execute if score #s9 gn.v matches 1.. positioned 0.5 448 0.5 run function gnomon:f9/run
execute if score #s10 gn.v matches 1.. positioned 0.5 496 0.5 run function gnomon:f10/run
execute as @e[type=item_display,tag=gn.circ] at @s run function gnomon:lib/circ
execute as @e[type=item_display,tag=gn.wave] at @s run function gnomon:lib/wave
execute as @e[type=item_display,tag=gn.beam] at @s run function gnomon:lib/beam
execute as @e[type=item_display,tag=gn.spin] at @s if entity @a[distance=..50] run tp @s ~ ~ ~ ~4 ~
execute if score #m4 gn.v matches 0 as @e[type=interaction,tag=gn.btn] if data entity @s interaction run function gnomon:btn/press
execute if score #m4 gn.v matches 1 as @a[scores={gn.in=1},distance=0..] at @s run function gnomon:player/guard
