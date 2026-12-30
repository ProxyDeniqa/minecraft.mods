scoreboard players set @s gn.floor 10
scoreboard players set @s gn.play 0
gamemode adventure @s[gamemode=!creative,gamemode=!spectator]
execute in gnomon:tower run tp @s 0.5 496 23.5 180 0
execute in gnomon:tower run spawnpoint @s 0 496 23
title @s times 5 45 10
title @s subtitle {"translate": "gnomon.num10", "color": "gray"}
title @s title {"translate": "gnomon.floor10", "color": "gold"}
execute in gnomon:tower positioned 0.5 496 23.5 run playsound minecraft:block.beacon.activate master @s ~ ~ ~ 0.7 1.4
