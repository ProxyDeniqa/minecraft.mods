execute if score #t1 gn.v matches 30 positioned 0.5 64 -8.5 run summon gnomon:scorpion ~ ~ ~ {Tags:["gn.e1","gn.guard1"]}
execute if score #t1 gn.v matches 30 run title @a[scores={gn.floor=1}] times 5 50 10
execute if score #t1 gn.v matches 30 run title @a[scores={gn.floor=1}] subtitle {"translate": "gnomon.sub.scorpion", "color": "gray"}
execute if score #t1 gn.v matches 30 run title @a[scores={gn.floor=1}] title {"translate": "entity.gnomon.scorpion", "color": "gold"}
execute if score #t1 gn.v matches 40.. unless entity @e[tag=gn.guard1] run scoreboard players add #g1 gn.v 1
execute if score #g1 gn.v matches 80.. run function gnomon:f1/win
