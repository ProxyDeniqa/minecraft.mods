scoreboard players set @s gn.best 9
advancement grant @s only gnomon:floor9
tellraw @s {"translate": "gnomon.story9", "color": "light_purple", "italic": true}
give @s minecraft:carrot_on_a_stick[custom_model_data=7310004,custom_data={gnomon:"noon"},unbreakable={show_in_tooltip:false},rarity="epic",custom_name='{"translate": "gnomon.item.noon", "color": "yellow", "italic": false}',lore=['{"translate": "gnomon.item.noon.l", "color": "gray", "italic": false}'],attribute_modifiers={modifiers:[{type:"minecraft:generic.attack_damage",amount:10d,operation:"add_value",slot:"mainhand",id:"minecraft:base_attack_damage"},{type:"minecraft:generic.attack_speed",amount:-2.4d,operation:"add_value",slot:"mainhand",id:"minecraft:base_attack_speed"}]}]
