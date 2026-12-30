scoreboard objectives add gn.v dummy
scoreboard objectives add gn.t dummy
scoreboard objectives add gn.use minecraft.used:minecraft.carrot_on_a_stick
scoreboard objectives add gn.die deathCount
scoreboard objectives add gn.sneak dummy
scoreboard objectives add gn.id dummy
scoreboard objectives add gn.in dummy
scoreboard objectives add gn.floor dummy
scoreboard objectives add gn.best dummy
scoreboard objectives add gn.play dummy
scoreboard objectives add gn.part dummy
scoreboard objectives add gn.done dummy
scoreboard objectives add gn.to dummy
scoreboard objectives add gn.tmp dummy
scoreboard objectives add gn.cp dummy
scoreboard objectives add gn.fall dummy
scoreboard objectives add gn.cd dummy
scoreboard objectives add gn.got dummy
scoreboard objectives add gn.wait dummy
scoreboard objectives add gn.talk dummy
scoreboard objectives add gn.fate dummy
scoreboard players set #c2 gn.v 2
scoreboard players set #c4 gn.v 4
scoreboard players set #c5 gn.v 5
scoreboard players set #c10 gn.v 10
scoreboard players set #c15 gn.v 15
scoreboard players set #c20 gn.v 20
scoreboard players set #c25 gn.v 25
scoreboard players set #c40 gn.v 40
scoreboard players set #c100 gn.v 100
execute unless score #b gn.v matches 0.. run scoreboard players set #b gn.v 0
execute unless score #id gn.v matches 0.. run scoreboard players set #id gn.v 0
bossbar add gnomon:f1 {"translate": "gnomon.floor1"}
bossbar add gnomon:f2 {"translate": "gnomon.floor2"}
bossbar add gnomon:f3 {"translate": "gnomon.floor3"}
bossbar add gnomon:f4 {"translate": "gnomon.floor4"}
bossbar add gnomon:f5 {"translate": "gnomon.floor5"}
bossbar add gnomon:f6 {"translate": "gnomon.floor6"}
bossbar add gnomon:f7 {"translate": "gnomon.floor7"}
bossbar add gnomon:f8 {"translate": "gnomon.floor8"}
bossbar add gnomon:f9 {"translate": "gnomon.floor9"}
bossbar add gnomon:f10 {"translate": "gnomon.floor10"}
bossbar set gnomon:f1 color yellow
bossbar set gnomon:f2 color blue
bossbar set gnomon:f3 color white
bossbar set gnomon:f4 color pink
bossbar set gnomon:f5 color white
bossbar set gnomon:f6 color purple
bossbar set gnomon:f7 color purple
bossbar set gnomon:f8 color green
bossbar set gnomon:f9 color yellow
bossbar set gnomon:f10 color red
execute unless score #s1 gn.v matches 0.. run scoreboard players set #s1 gn.v 0
execute unless score #s2 gn.v matches 0.. run scoreboard players set #s2 gn.v 0
execute unless score #s3 gn.v matches 0.. run scoreboard players set #s3 gn.v 0
execute unless score #s4 gn.v matches 0.. run scoreboard players set #s4 gn.v 0
execute unless score #s5 gn.v matches 0.. run scoreboard players set #s5 gn.v 0
execute unless score #s6 gn.v matches 0.. run scoreboard players set #s6 gn.v 0
execute unless score #s7 gn.v matches 0.. run scoreboard players set #s7 gn.v 0
execute unless score #s8 gn.v matches 0.. run scoreboard players set #s8 gn.v 0
execute unless score #s9 gn.v matches 0.. run scoreboard players set #s9 gn.v 0
execute unless score #s10 gn.v matches 0.. run scoreboard players set #s10 gn.v 0
