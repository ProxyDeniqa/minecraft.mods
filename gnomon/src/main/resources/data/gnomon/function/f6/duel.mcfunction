execute if score #t6 gn.v matches 30 positioned 0.5 304 -8.5 run summon gnomon:tidan ~ ~ ~ {Tags:["gn.e6","gn.guard6"]}
execute if score #t6 gn.v matches 30 run title @a[scores={gn.floor=6}] times 5 50 10
execute if score #t6 gn.v matches 30 run title @a[scores={gn.floor=6}] subtitle {"translate": "gnomon.sub.tidan", "color": "gray"}
execute if score #t6 gn.v matches 30 run title @a[scores={gn.floor=6}] title {"translate": "entity.gnomon.tidan", "color": "gold"}
execute if score #t6 gn.v matches 40.. unless entity @e[tag=gn.guard6] run scoreboard players add #g6 gn.v 1
execute if score #g6 gn.v matches 80.. run function gnomon:f6/win
