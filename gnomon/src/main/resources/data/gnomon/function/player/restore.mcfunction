scoreboard players set @s gn.in 0
scoreboard players set @s gn.floor -1
scoreboard players set @s gn.play 0
scoreboard players set @s gn.part 0
scoreboard players set @s gn.done 0
data remove storage gnomon:tmp r
execute store result storage gnomon:tmp id int 1 run scoreboard players get @s gn.id
function gnomon:player/load with storage gnomon:tmp
execute if data storage gnomon:tmp r{gm:0} run gamemode survival @s
execute if data storage gnomon:tmp r{gm:1} run gamemode creative @s
execute if data storage gnomon:tmp r{gm:2} run gamemode adventure @s
execute if data storage gnomon:tmp r{gm:3} run gamemode spectator @s
execute if data storage gnomon:tmp r.sx run function gnomon:player/respawn_old with storage gnomon:tmp r
execute unless data storage gnomon:tmp r.sx run function gnomon:player/respawn_new with storage gnomon:tmp r
