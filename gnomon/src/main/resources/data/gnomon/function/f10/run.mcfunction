scoreboard players add #t10 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f10 players @a[scores={gn.floor=10}]
execute unless entity @a[scores={gn.floor=10,gn.play=1}] run return run function gnomon:f10/end
execute if score #s10 gn.v matches 1 if score #t10 gn.v matches 70.. run return run function gnomon:f10/begin
execute if score #s10 gn.v matches 2 run return run function gnomon:f10/trial
execute if score #s10 gn.v matches 3 run function gnomon:f10/duel
