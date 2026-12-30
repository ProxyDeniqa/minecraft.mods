scoreboard players set #s1 gn.v 2
scoreboard players set #t1 gn.v 0
execute store result score #n1 gn.v if entity @a[scores={gn.floor=1,gn.play=1}]
scoreboard players set #w1 gn.v 0
function gnomon:f1/next
