execute if score #t5 gn.v matches 30 positioned 0.5 256 -8.5 run summon gnomon:mara ~ ~ ~ {Tags:["gn.e5","gn.guard5"]}
execute if score #t5 gn.v matches 30 run title @a[scores={gn.floor=5}] times 5 50 10
execute if score #t5 gn.v matches 30 run title @a[scores={gn.floor=5}] subtitle {"translate": "gnomon.sub.mara", "color": "gray"}
execute if score #t5 gn.v matches 30 run title @a[scores={gn.floor=5}] title {"translate": "entity.gnomon.mara", "color": "gold"}
execute if score #t5 gn.v matches 40.. unless entity @e[tag=gn.guard5] run scoreboard players add #g5 gn.v 1
execute if score #g5 gn.v matches 80.. run function gnomon:f5/win
