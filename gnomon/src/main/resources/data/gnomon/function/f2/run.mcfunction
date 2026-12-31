scoreboard players add #t2 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f2 players @a[scores={gn.floor=2}]
execute unless entity @a[scores={gn.floor=2,gn.play=1}] run return run function gnomon:f2/end
execute if score #s2 gn.v matches 1 if score #t2 gn.v matches 70.. run return run function gnomon:f2/begin
execute if score #s2 gn.v matches 2 run return run function gnomon:f2/trial
