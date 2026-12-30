scoreboard players set @s gn.part 0
scoreboard players set @s gn.done 1
title @s subtitle {"translate": "gnomon.pass2", "color": "gray"}
title @s title {"translate": "gnomon.pass", "color": "green"}
playsound minecraft:ui.toast.challenge_complete master @s ~ ~ ~ 0.8 1.2
execute if score @s gn.best matches ..8 run function gnomon:f9/first
experience add @s 110 points
