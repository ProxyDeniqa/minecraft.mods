scoreboard players set @s gn.wait 0
execute if score @s gn.in matches 1 run return 0
execute unless score @s gn.id matches 1.. run function gnomon:player/newid
execute unless score @s gn.best matches 0.. run scoreboard players set @s gn.best 0
execute unless score @s gn.talk matches 0.. run scoreboard players set @s gn.talk 0
execute store result storage gnomon:tmp id int 1 run scoreboard players get @s gn.id
function gnomon:player/save with storage gnomon:tmp
scoreboard players set @s gn.got 1
scoreboard players set @s gn.play 0
ride @s dismount
playsound minecraft:block.bell.resonate master @s ~ ~ ~ 1 0.6
function gnomon:go/f0
scoreboard players set @s gn.in 1
advancement grant @s only gnomon:root
tellraw @s {"translate": "gnomon.hint", "color": "gray"}
