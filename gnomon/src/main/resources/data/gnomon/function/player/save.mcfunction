$data modify storage gnomon:players p$(id) set value {}
$data modify storage gnomon:players p$(id).x set from entity @s Pos[0]
$data modify storage gnomon:players p$(id).y set from entity @s Pos[1]
$data modify storage gnomon:players p$(id).z set from entity @s Pos[2]
$data modify storage gnomon:players p$(id).dim set from entity @s Dimension
$data modify storage gnomon:players p$(id).gm set from entity @s playerGameType
$data modify storage gnomon:players p$(id).sx set from entity @s SpawnX
$data modify storage gnomon:players p$(id).sy set from entity @s SpawnY
$data modify storage gnomon:players p$(id).sz set from entity @s SpawnZ
$data modify storage gnomon:players p$(id).sd set from entity @s SpawnDimension
