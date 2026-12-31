execute if score #t10 gn.v matches 30 positioned 0.5 496 -8.5 run summon gnomon:dragon ~ ~ ~ {Tags:["gn.e10","gn.guard10"]}
execute if score #t10 gn.v matches 30 run title @a[scores={gn.floor=10}] times 5 50 10
execute if score #t10 gn.v matches 30 run title @a[scores={gn.floor=10}] subtitle {"translate": "gnomon.sub.dragon", "color": "gray"}
execute if score #t10 gn.v matches 30 run title @a[scores={gn.floor=10}] title {"translate": "entity.gnomon.dragon", "color": "gold"}
execute if score #t10 gn.v matches 40.. unless entity @e[tag=gn.guard10] run scoreboard players add #g10 gn.v 1
execute if score #g10 gn.v matches 80.. run function gnomon:f10/win
