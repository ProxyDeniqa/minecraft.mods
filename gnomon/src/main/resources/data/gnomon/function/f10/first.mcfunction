scoreboard players set @s gn.best 10
advancement grant @s only gnomon:floor10
tellraw @s {"translate": "gnomon.story10", "color": "light_purple", "italic": true}
give @s minecraft:golden_helmet[unbreakable={},rarity="epic",enchantment_glint_override=true,custom_data={gnomon:"crown"},custom_name='{"translate": "gnomon.item.crown", "color": "gold", "italic": false}',lore=['{"translate": "gnomon.item.crown.l", "color": "gray", "italic": false}'],attribute_modifiers={modifiers:[{type:"minecraft:generic.armor",amount:5d,operation:"add_value",slot:"head",id:"gnomon:crown_armor"},{type:"minecraft:generic.armor_toughness",amount:3d,operation:"add_value",slot:"head",id:"gnomon:crown_tough"}]}]
give @s minecraft:nether_star
