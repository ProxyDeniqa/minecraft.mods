scoreboard players set #s3 gn.v 2
scoreboard players set #t3 gn.v 0
execute store result score #n3 gn.v if entity @a[scores={gn.floor=3,gn.play=1}]
scoreboard players set #w3 gn.v 0
function gnomon:f3/round
