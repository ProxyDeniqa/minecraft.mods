title @a[scores={gn.wait=1}] actionbar {"translate": "gnomon.waking", "color": "gold"}
execute if score #b gn.v matches 1 unless score #ld gn.v matches 1 if loaded -24 64 -24 if loaded -24 64 -8 if loaded -24 64 8 if loaded -24 64 24 if loaded -8 64 -24 if loaded -8 64 -8 if loaded -8 64 8 if loaded -8 64 24 if loaded 8 64 -24 if loaded 8 64 -8 if loaded 8 64 8 if loaded 8 64 24 if loaded 24 64 -24 if loaded 24 64 -8 if loaded 24 64 8 if loaded 24 64 24 run scoreboard players set #ld gn.v 1
execute if score #ld gn.v matches 1 run scoreboard players add #b gn.v 1
execute if score #b gn.v matches 5 run function gnomon:build/f0
execute if score #b gn.v matches 10 run function gnomon:build/f1
execute if score #b gn.v matches 15 run function gnomon:build/f2
execute if score #b gn.v matches 20 run function gnomon:build/f3
execute if score #b gn.v matches 25 run function gnomon:build/f4
execute if score #b gn.v matches 30 run function gnomon:build/f5
execute if score #b gn.v matches 35 run function gnomon:build/f6
execute if score #b gn.v matches 40 run function gnomon:build/f7
execute if score #b gn.v matches 45 run function gnomon:build/f8
execute if score #b gn.v matches 50 run function gnomon:build/f9
execute if score #b gn.v matches 55 run function gnomon:build/f10
execute if score #b gn.v matches 60 run function gnomon:build/f11
execute if score #b gn.v matches 70 run function gnomon:build/finish
