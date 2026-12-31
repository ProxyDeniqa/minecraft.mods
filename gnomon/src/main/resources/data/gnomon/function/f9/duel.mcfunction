execute if score #t9 gn.v matches 30 positioned 0.5 448 -8.5 run summon gnomon:goran ~ ~ ~ {Tags:["gn.e9","gn.guard9"]}
execute if score #t9 gn.v matches 30 run title @a[scores={gn.floor=9}] times 5 50 10
execute if score #t9 gn.v matches 30 run title @a[scores={gn.floor=9}] subtitle {"translate": "gnomon.sub.goran", "color": "gray"}
execute if score #t9 gn.v matches 30 run title @a[scores={gn.floor=9}] title {"translate": "entity.gnomon.goran", "color": "gold"}
execute if score #t9 gn.v matches 40.. unless entity @e[tag=gn.guard9] run scoreboard players add #g9 gn.v 1
execute if score #g9 gn.v matches 80.. run function gnomon:f9/win
