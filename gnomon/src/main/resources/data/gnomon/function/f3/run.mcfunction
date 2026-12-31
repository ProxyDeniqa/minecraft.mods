scoreboard players add #t3 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f3 players @a[scores={gn.floor=3}]
execute unless entity @a[scores={gn.floor=3,gn.play=1}] run return run function gnomon:f3/end
execute if score #s3 gn.v matches 1 if score #t3 gn.v matches 70.. run return run function gnomon:f3/begin
execute if score #s3 gn.v matches 2 run return run function gnomon:f3/trial
execute if score #s3 gn.v matches 3 run function gnomon:f3/duel
