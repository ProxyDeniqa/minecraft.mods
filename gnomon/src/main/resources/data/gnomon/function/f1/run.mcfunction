scoreboard players add #t1 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f1 players @a[scores={gn.floor=1}]
execute unless entity @a[scores={gn.floor=1,gn.play=1}] run return run function gnomon:f1/end
execute if score #s1 gn.v matches 1 if score #t1 gn.v matches 70.. run return run function gnomon:f1/begin
execute if score #s1 gn.v matches 2 run return run function gnomon:f1/trial
execute if score #s1 gn.v matches 3 run function gnomon:f1/duel
