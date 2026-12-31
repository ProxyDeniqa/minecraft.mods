scoreboard players add #t9 gn.v 1
execute if score #m20 gn.v matches 0 run bossbar set gnomon:f9 players @a[scores={gn.floor=9}]
execute unless entity @a[scores={gn.floor=9,gn.play=1}] run return run function gnomon:f9/end
execute if score #s9 gn.v matches 1 if score #t9 gn.v matches 70.. run return run function gnomon:f9/begin
execute if score #s9 gn.v matches 2 run return run function gnomon:f9/trial
execute if score #s9 gn.v matches 3 run function gnomon:f9/duel
