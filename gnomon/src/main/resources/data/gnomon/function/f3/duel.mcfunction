execute if score #t3 gn.v matches 30 positioned 0.5 160 -8.5 run summon gnomon:iva ~ ~ ~ {Tags:["gn.e3","gn.guard3"]}
execute if score #t3 gn.v matches 30 run title @a[scores={gn.floor=3}] times 5 50 10
execute if score #t3 gn.v matches 30 run title @a[scores={gn.floor=3}] subtitle {"translate": "gnomon.sub.iva", "color": "gray"}
execute if score #t3 gn.v matches 30 run title @a[scores={gn.floor=3}] title {"translate": "entity.gnomon.iva", "color": "gold"}
execute if score #t3 gn.v matches 40.. unless entity @e[tag=gn.guard3] run scoreboard players add #g3 gn.v 1
execute if score #g3 gn.v matches 80.. run function gnomon:f3/win
