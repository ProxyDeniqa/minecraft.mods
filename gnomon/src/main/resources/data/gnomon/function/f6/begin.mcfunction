scoreboard players set #s6 gn.v 2
scoreboard players set #t6 gn.v 0
execute store result score #n6 gn.v if entity @a[scores={gn.floor=6,gn.play=1}]
scoreboard players set #got6 gn.v 0
scoreboard players set #need6 gn.v 14
execute if score #n6 gn.v matches 2.. run scoreboard players add #need6 gn.v 6
execute if score #n6 gn.v matches 3.. run scoreboard players add #need6 gn.v 6
execute if score #n6 gn.v matches 4.. run scoreboard players add #need6 gn.v 6
execute if score #n6 gn.v matches 5.. run scoreboard players add #need6 gn.v 6
execute if score #n6 gn.v matches 6.. run scoreboard players add #need6 gn.v 6
execute store result bossbar gnomon:f6 max run scoreboard players get #need6 gn.v
scoreboard players set #c7 gn.v 7
