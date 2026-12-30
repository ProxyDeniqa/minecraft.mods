scoreboard players add #clock gn.v 1
scoreboard players operation #m4 gn.v = #clock gn.v
scoreboard players operation #m4 gn.v %= #c4 gn.v
scoreboard players operation #m20 gn.v = #clock gn.v
scoreboard players operation #m20 gn.v %= #c20 gn.v
execute as @a[scores={gn.use=1..}] at @s run function gnomon:item/use
scoreboard players remove @a[scores={gn.cd=1..}] gn.cd 1
execute as @a[scores={gn.die=1..}] run function gnomon:player/died
execute as @a[scores={gn.in=1}] at @s unless dimension gnomon:tower run function gnomon:player/lost
execute if score #b gn.v matches 1..99 in gnomon:tower run function gnomon:build/step
execute in gnomon:tower if entity @a[distance=0..] run function gnomon:tower_tick
execute if score #m20 gn.v matches 0 run function gnomon:second
