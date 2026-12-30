execute if score @s gn.fate matches 1.. run return run tellraw @s {"translate": "gnomon.fated", "color": "gray"}
scoreboard players set @s gn.fate 2
advancement grant @s only gnomon:free
give @s minecraft:carrot_on_a_stick[custom_model_data=7310005,custom_data={gnomon:"sky"},unbreakable={show_in_tooltip:false},rarity="epic",custom_name='{"translate": "gnomon.item.sky", "color": "aqua", "italic": false}',lore=['{"translate": "gnomon.item.sky.l", "color": "gray", "italic": false}']]
particle minecraft:smoke ~ ~1 ~ 0.5 1 0.5 0.1 100
playsound minecraft:block.beacon.deactivate master @a[scores={gn.in=1}] ~ ~ ~ 1 0.6
tellraw @a [{"selector":"@s","color":"aqua"},{"text":" "},{"translate": "gnomon.free", "color": "white"}]
