scoreboard players set #ph10 gn.v 2
tellraw @a[scores={gn.floor=10}] {"translate": "gnomon.phase2", "color": "gold"}
playsound minecraft:entity.ender_dragon.growl hostile @a[distance=..60] ~ ~ ~ 1 1.4
function gnomon:f10/starfall
scoreboard players set #cd10 gn.v 60
