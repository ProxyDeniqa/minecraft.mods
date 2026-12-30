execute unless block -7 405 -1 minecraft:light_blue_stained_glass run return 0
fill -7 405 -1 -6 405 0 minecraft:air
particle minecraft:block{block_state:"minecraft:light_blue_stained_glass"} -6 405.5 0 0.6 0.3 0.6 0 60
playsound minecraft:block.glass.break master @a[distance=..40] ~ ~ ~ 1.5 0.8
