scoreboard players set @s gn.best 7
advancement grant @s only gnomon:floor7
tellraw @s {"translate": "gnomon.story7", "color": "light_purple", "italic": true}
give @s minecraft:carrot_on_a_stick[custom_model_data=7310003,custom_data={gnomon:"dusk"},unbreakable={show_in_tooltip:false},rarity="epic",custom_name='{"translate": "gnomon.item.dusk", "color": "dark_purple", "italic": false}',lore=['{"translate": "gnomon.item.dusk.l", "color": "gray", "italic": false}'],attribute_modifiers={modifiers:[{type:"minecraft:generic.attack_damage",amount:7d,operation:"add_value",slot:"mainhand",id:"minecraft:base_attack_damage"},{type:"minecraft:generic.attack_speed",amount:-1.8d,operation:"add_value",slot:"mainhand",id:"minecraft:base_attack_speed"}]}]
