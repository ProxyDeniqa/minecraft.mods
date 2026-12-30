particle minecraft:flame ~ ~0.3 ~ 1.3 0.2 1.3 0.05 60
particle minecraft:lava ~ ~0.3 ~ 1 0.2 1 0 12
particle minecraft:flash ~ ~0.6 ~
playsound minecraft:entity.generic.explode hostile @a ~ ~ ~ 0.6 1.5
execute as @a[distance=..3,scores={gn.play=1}] run damage @s 8 gnomon:sunfire
kill @s
