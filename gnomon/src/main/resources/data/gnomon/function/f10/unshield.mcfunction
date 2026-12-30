scoreboard players set #sh10 gn.v 0
scoreboard players set #stun10 gn.v 100
data merge entity @s {Invulnerable:0b}
playsound minecraft:block.glass.break hostile @a[distance=..60] ~ ~ ~ 2 0.5
title @a[scores={gn.floor=10,gn.play=1}] actionbar {"translate": "gnomon.stun", "color": "green"}
