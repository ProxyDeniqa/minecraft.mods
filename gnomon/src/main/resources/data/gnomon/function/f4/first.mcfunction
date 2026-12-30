scoreboard players set @s gn.best 4
advancement grant @s only gnomon:floor4
tellraw @s {"translate": "gnomon.story4", "color": "light_purple", "italic": true}
give @s minecraft:carrot_on_a_stick[custom_model_data=7310002,custom_data={gnomon:"dawn"},unbreakable={show_in_tooltip:false},rarity="epic",custom_name='{"translate": "gnomon.item.dawn", "color": "light_purple", "italic": false}',lore=['{"translate": "gnomon.item.dawn.l", "color": "gray", "italic": false}'],attribute_modifiers={modifiers:[{type:"minecraft:generic.attack_damage",amount:8d,operation:"add_value",slot:"mainhand",id:"minecraft:base_attack_damage"},{type:"minecraft:generic.attack_speed",amount:-2.2d,operation:"add_value",slot:"mainhand",id:"minecraft:base_attack_speed"}]}]
