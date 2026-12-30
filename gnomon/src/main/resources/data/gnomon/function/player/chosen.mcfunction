scoreboard players set @s gn.got 1
give @s minecraft:carrot_on_a_stick[custom_model_data=7310001,custom_data={gnomon:"invite"},unbreakable={show_in_tooltip:false},rarity="rare",custom_name='{"translate": "gnomon.item.invite", "color": "gold", "italic": false}',lore=['{"translate": "gnomon.item.invite.l", "color": "gray", "italic": false}']]
particle minecraft:end_rod ~ ~6 ~ 0.1 6 0.1 0.02 150
particle minecraft:firework ~ ~0.3 ~ 0.5 0.2 0.5 0.1 40
playsound minecraft:block.amethyst_block.chime master @s ~ ~ ~ 2 0.6
playsound minecraft:entity.firework_rocket.twinkle master @s ~ ~ ~ 1 0.7
tellraw @s {"translate": "gnomon.chosen1", "color": "gold"}
tellraw @s {"translate": "gnomon.chosen2", "color": "gray"}
