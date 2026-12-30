execute unless block -4 405 -13 minecraft:light_blue_stained_glass run return 0
fill -4 405 -13 -3 405 -12 minecraft:air
particle minecraft:block{block_state:"minecraft:light_blue_stained_glass"} -3 405.5 -12 0.6 0.3 0.6 0 60
playsound minecraft:block.glass.break master @a[distance=..40] ~ ~ ~ 1.5 0.8
