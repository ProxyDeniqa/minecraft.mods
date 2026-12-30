execute if entity @s[tag=gn.black] as @a[scores={gn.floor=6,gn.play=1},distance=..1.9] run damage @s 5 gnomon:sunfire
execute if entity @s[tag=gn.black] if score #got6 gn.v matches 1.. run scoreboard players remove #got6 gn.v 1
execute if entity @s[tag=gn.gold] run scoreboard players add #got6 gn.v 1
execute if entity @s[tag=gn.gold] run playsound minecraft:block.amethyst_block.chime master @a[distance=..40] ~ ~ ~ 2 1.6
particle minecraft:end_rod ~ ~1 ~ 0.3 0.3 0.3 0.1 20
kill @s
