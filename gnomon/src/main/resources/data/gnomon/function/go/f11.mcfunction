scoreboard players set @s gn.floor 11
scoreboard players set @s gn.play 0
gamemode adventure @s[gamemode=!creative,gamemode=!spectator]
execute in gnomon:tower run tp @s 0.5 544 23.5 180 0
execute in gnomon:tower run spawnpoint @s 0 544 23
title @s times 5 45 10
title @s subtitle {"translate": "gnomon.num11", "color": "gray"}
title @s title {"translate": "gnomon.floor11", "color": "gold"}
execute in gnomon:tower positioned 0.5 544 23.5 run playsound minecraft:block.beacon.activate master @s ~ ~ ~ 0.7 1.4
advancement grant @s only gnomon:summit
tellraw @s {"translate": "gnomon.summit", "color": "aqua"}
