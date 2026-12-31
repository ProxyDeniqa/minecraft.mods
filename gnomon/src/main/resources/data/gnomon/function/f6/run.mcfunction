scoreboard players add #t6 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f6 players @a[scores={gn.floor=6}]
execute unless entity @a[scores={gn.floor=6,gn.play=1}] run return run function gnomon:f6/end
execute if score #s6 gn.v matches 1 if score #t6 gn.v matches 70.. run return run function gnomon:f6/begin
execute if score #s6 gn.v matches 2 run return run function gnomon:f6/trial
execute if score #s6 gn.v matches 3 run function gnomon:f6/duel
