scoreboard players add #t5 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f5 players @a[scores={gn.floor=5}]
execute unless entity @a[scores={gn.floor=5,gn.play=1}] run return run function gnomon:f5/end
execute if score #s5 gn.v matches 1 if score #t5 gn.v matches 70.. run return run function gnomon:f5/begin
execute if score #s5 gn.v matches 2 run return run function gnomon:f5/trial
execute if score #s5 gn.v matches 3 run function gnomon:f5/duel
