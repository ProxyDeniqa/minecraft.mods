execute if score @s gn.fate matches 1.. run return run tellraw @s {"translate": "gnomon.fated", "color": "gray"}
scoreboard players set @s gn.fate 1
advancement grant @s only gnomon:heir
particle minecraft:end_rod ~ ~1 ~ 0.5 1 0.5 0.2 100
playsound minecraft:ui.toast.challenge_complete master @a[scores={gn.in=1}] ~ ~ ~ 1 0.8
tellraw @a [{"selector":"@s","color":"gold"},{"text":" "},{"translate": "gnomon.heir", "color": "yellow"}]
