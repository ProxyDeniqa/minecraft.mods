scoreboard players add #t4 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f4 players @a[scores={gn.floor=4}]
execute unless entity @a[scores={gn.floor=4,gn.play=1}] run return run function gnomon:f4/end
execute if score #s4 gn.v matches 1 if score #t4 gn.v matches 70.. run return run function gnomon:f4/begin
execute if score #s4 gn.v matches 2 run return run function gnomon:f4/trial
