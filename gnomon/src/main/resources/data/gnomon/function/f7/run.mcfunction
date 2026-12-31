scoreboard players add #t7 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f7 players @a[scores={gn.floor=7}]
execute unless entity @a[scores={gn.floor=7,gn.play=1}] run return run function gnomon:f7/end
execute if score #s7 gn.v matches 1 if score #t7 gn.v matches 70.. run return run function gnomon:f7/begin
execute if score #s7 gn.v matches 2 run return run function gnomon:f7/trial
