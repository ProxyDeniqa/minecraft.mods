scoreboard players add #t8 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f8 players @a[scores={gn.floor=8}]
execute unless entity @a[scores={gn.floor=8,gn.play=1}] run return run function gnomon:f8/end
execute if score #s8 gn.v matches 1 if score #t8 gn.v matches 70.. run return run function gnomon:f8/begin
execute if score #s8 gn.v matches 2 run return run function gnomon:f8/trial
