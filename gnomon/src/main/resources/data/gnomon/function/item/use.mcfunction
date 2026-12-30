scoreboard players set @s gn.use 0
execute if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{gnomon:"invite"}] run return run function gnomon:item/invite
execute if score @s gn.cd matches 1.. run return 0
execute if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{gnomon:"dawn"}] run return run function gnomon:item/dawn
execute if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{gnomon:"dusk"}] run return run function gnomon:item/dusk
execute if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{gnomon:"noon"}] run return run function gnomon:item/noon
execute if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{gnomon:"sky"}] run return run function gnomon:item/sky
