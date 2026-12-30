playsound minecraft:block.lantern.place master @s ~ ~ ~ 1 1.3
execute if score @s gn.floor matches 11 run return run tellraw @s ["",{"translate":"gnomon.npc","color":"gold"},{"text":": "},{"translate": "gnomon.talk99", "color": "white"}]
execute if score @s gn.talk matches 0 run tellraw @s ["",{"translate":"gnomon.npc","color":"gold"},{"text":": "},{"translate": "gnomon.talk0", "color": "white"}]
execute if score @s gn.talk matches 1 run tellraw @s ["",{"translate":"gnomon.npc","color":"gold"},{"text":": "},{"translate": "gnomon.talk1", "color": "white"}]
execute if score @s gn.talk matches 2 run tellraw @s ["",{"translate":"gnomon.npc","color":"gold"},{"text":": "},{"translate": "gnomon.talk2", "color": "white"}]
execute if score @s gn.talk matches 3 run tellraw @s ["",{"translate":"gnomon.npc","color":"gold"},{"text":": "},{"translate": "gnomon.talk3", "color": "white"}]
execute if score @s gn.talk matches 4 run tellraw @s ["",{"translate":"gnomon.npc","color":"gold"},{"text":": "},{"translate": "gnomon.talk4", "color": "white"}]
execute if score @s gn.talk matches 5 run tellraw @s ["",{"translate":"gnomon.npc","color":"gold"},{"text":": "},{"translate": "gnomon.talk5", "color": "white"}]
scoreboard players add @s gn.talk 1
execute if score @s gn.talk matches 6.. run scoreboard players set @s gn.talk 0
