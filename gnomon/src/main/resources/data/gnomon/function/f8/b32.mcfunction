execute unless block -1 405 -1 minecraft:light_blue_stained_glass run return 0
fill -1 405 -1 0 405 0 minecraft:air
particle minecraft:block{block_state:"minecraft:light_blue_stained_glass"} 0 405.5 0 0.6 0.3 0.6 0 60
playsound minecraft:block.glass.break master @a[distance=..40] ~ ~ ~ 1.5 0.8
