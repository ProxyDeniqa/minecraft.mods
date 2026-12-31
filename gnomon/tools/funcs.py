import json,os,math,shutil
OUT='/home/claude/mod';D=OUT+'/data/gnomon'
CMD=json.load(open('cmd.json'));META=json.load(open('meta.json'))
RU={};EN={};F={}
B=lambda k:16+48*k
def tr(key,ru,en,**kw): RU['gnomon.'+key]=ru;EN['gnomon.'+key]=en;return json.dumps(dict(translate='gnomon.'+key,**kw),ensure_ascii=False)
def fn(name,*lines):
    o=[]
    for l in lines: o+=l.strip('\n').split('\n') if isinstance(l,str) else l
    assert name not in F,name; F[name]=[x.strip() for x in o if x.strip()]
def wj(p,o): os.makedirs(os.path.dirname(p),exist_ok=True);json.dump(o,open(p,'w'),ensure_ascii=False,indent=1)
IT=lambda m:'item:{id:"minecraft:carrot_on_a_stick",count:1,components:{"minecraft:custom_model_data":%d}}'%CMD[m]
def disp(m,tags,s=1,extra='',light=True,y=0,sc=None):
    sc=sc or(s,s,s)
    return 'item_display ~ ~%s ~ {Tags:[%s],%s,%stransformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%sf,%sf,%sf]}%s}'%(y or '',','.join('"%s"'%t for t in tags),IT(m),'brightness:{sky:15,block:15},' if light else '',*sc,(','+extra) if extra else '')
def attrs(**k): 
    n=dict(hp='generic.max_health',spd='generic.movement_speed',dmg='generic.attack_damage',fol='generic.follow_range',kb='generic.knockback_resistance',scale='generic.scale',rein='zombie.spawn_reinforcements',arm='generic.armor')
    return 'attributes:['+','.join('{id:"minecraft:%s",base:%sd}'%(n[a],v) for a,v in k.items())+']'
def item(which):
    return ITEMS[which]
nm=lambda key,ru,en,color:tr(key,ru,en,color=color,italic=False)
def lore(ls): return "lore=["+','.join("'%s'"%l for l in ls)+"]"
def blade(tag,m,name,l,dmg,spd):
    return f"""minecraft:carrot_on_a_stick[custom_model_data={CMD[m]},custom_data={{gnomon:"{tag}"}},unbreakable={{show_in_tooltip:false}},rarity="epic",custom_name='{name}',{lore(l)},attribute_modifiers={{modifiers:[{{type:"minecraft:generic.attack_damage",amount:{dmg}d,operation:"add_value",slot:"mainhand",id:"minecraft:base_attack_damage"}},{{type:"minecraft:generic.attack_speed",amount:{spd}d,operation:"add_value",slot:"mainhand",id:"minecraft:base_attack_speed"}}]}}]"""
g=lambda k,ru,en:nm(k,ru,en,'gray')
INV_N=nm('item.invite','Приглашение в Гномон','Invitation to the Gnomon','gold');INV_L=g('item.invite.l','ПКМ — войти в Башню. Внутри: присесть + ПКМ — выйти','Right-click to enter the Tower. Inside: sneak + right-click to leave')
ITEMS=dict(invite=f"""minecraft:carrot_on_a_stick[custom_model_data={CMD['invite']},custom_data={{gnomon:"invite"}},unbreakable={{show_in_tooltip:false}},rarity="rare",custom_name='{INV_N}',{lore([INV_L])}]""",
 dawn=blade('dawn','blade_dawn',nm('item.dawn','Жало Рассвета','Sting of Dawn','light_purple'),[g('item.dawn.l','ПКМ: луч восхода (10 урона, 3 с)','Right-click: sunrise ray (10 damage, 3 s)')],8,-2.2),
 dusk=blade('dusk','blade_dusk',nm('item.dusk','Коготь Заката','Claw of Dusk','dark_purple'),[g('item.dusk.l','ПКМ: шаг сквозь тень на 8 блоков (5 с)','Right-click: shadow step, 8 blocks (5 s)')],7,-1.8),
 noon=blade('noon','blade_noon',nm('item.noon','Сердце Полудня','Heart of Noon','yellow'),[g('item.noon.l','ПКМ: вспышка вокруг (14 урона) и лечение (12 с)','Right-click: burst around you (14 damage) and healing (12 s)')],10,-2.4),
 crown=f"""minecraft:golden_helmet[unbreakable={{}},rarity="epic",enchantment_glint_override=true,custom_data={{gnomon:"crown"}},custom_name='{nm('item.crown','Корона Гелиарха','Crown of Heliarch','gold')}',{lore([g('item.crown.l','Надета: огнестойкость и ночное зрение','While worn: fire resistance and night vision')])},attribute_modifiers={{modifiers:[{{type:"minecraft:generic.armor",amount:5d,operation:"add_value",slot:"head",id:"gnomon:crown_armor"}},{{type:"minecraft:generic.armor_toughness",amount:3d,operation:"add_value",slot:"head",id:"gnomon:crown_tough"}}]}}]""",
 sky=f"""minecraft:carrot_on_a_stick[custom_model_data={CMD['skyshard']},custom_data={{gnomon:"sky"}},unbreakable={{show_in_tooltip:false}},rarity="epic",custom_name='{nm('item.sky','Осколок настоящего неба','Shard of the True Sky','aqua')}',{lore([g('item.sky.l','ПКМ: плавное падение и прыгучесть на 20 с','Right-click: slow falling and jump boost for 20 s')])}]""")
P='@a[scores={gn.floor=%d,gn.play=1}]';ALL='@a[scores={gn.floor=%d}]'
NAMES={0:('Подножие','The Foot'),1:('Зал Фонарщика',"Lamplighter's Hall"),2:('Лестница Ламп','Stair of Lamps'),3:('Циферблат','The Dial'),4:('Сад Рассвета','Garden of Dawn'),5:('Последний Фитиль','The Last Wick'),6:('Звездопад','Starfall'),7:('Театр Заката','Theatre of Dusk'),8:('Мост Памяти','Bridge of Memory'),9:('Арена Полудня','Arena of Noon'),10:('Трон Гелиарха','Throne of Heliarch'),11:('Настоящее небо','The True Sky')}
RULE={1:('Переживите три волны теней','Survive three waves of shades'),2:('Поднимитесь по лампам наверх за 4 минуты','Climb the lamps to the top within 4 minutes'),3:('Тень всегда напротив ЗОЛОТОГО солнца. Встаньте на её час до удара гонга','The shadow lies opposite the GOLDEN sun. Stand on its hour before the gong'),4:('Дуэль с Принцессой Зарой. Уходите из огненных кругов','Duel Princess Zara. Leave the burning circles'),5:('90 секунд не подпускайте мотыльков тьмы к свече','Keep the dark moths off the candle for 90 seconds'),6:('Ловите золотые звёзды. Чёрные — обжигают','Catch golden stars. Black ones burn'),7:('Дуэль с Принцессой Весперой. Прыгайте через волну','Duel Princess Vespera. Jump over the wave'),8:('Запомните светлый путь. Три падения — и вы выбыли','Memorise the lit path. Three falls and you are out'),9:('Дуэль с Принцессой Элиадой. Ударьте все кристаллы, чтобы снять щит','Duel Princess Eliada. Strike every crystal to break her shield'),10:('Король-Полдень Гелиарх. Помните всё, чему учила Башня','Heliarch, the Noon King. Remember all the Tower taught you')}
STORY={1:('Фитиль шепчет: «Те огни над головой… их зажигают вручную».','Wick whispers: "Those lights above... someone lights them by hand."'),2:('Вы дотронулись до звезды. Она тёплая, стеклянная и висит на цепи.','You touched a star. It is warm, made of glass, and hangs from a chain.'),3:('Тень не лжёт. Лжёт только солнце, которое её отбрасывает.','The shadow does not lie. Only the sun that casts it does.'),4:('Зара: «Отец дал нам свет, но запретил смотреть вверх».','Zara: "Father gave us light, but forbade us to look up."'),5:('Мотыльки летели не на свечу. Они летели прочь от потолка.','The moths were not drawn to the candle. They were fleeing the ceiling.'),6:('На каждой упавшей звезде — клеймо: солнце с двенадцатью лучами.','Every fallen star bears a brand: a sun with twelve rays.'),7:('Веспера: «Я видела настоящий закат. Однажды. За это меня заперли здесь».','Vespera: "I saw a real sunset. Once. That is why I am locked in here."'),8:('Мост помнит всех, кто шёл. Ни один след не ведёт обратно.','The bridge remembers all who walked. No footprint leads back.'),9:('Элиада: «Он боится не вас. Он боится, что погаснет — и никто не заметит».','Eliada: "He does not fear you. He fears going out, and no one noticing."'),10:('Гелиарх: «Поднимись… и скажи, на месте ли они. Настоящие».','Heliarch: "Go up... and tell me if they are still there. The real ones."')}
FN={k:tr(f'floor{k}',*NAMES[k]) for k in NAMES}
fl=lambda k,**kw:json.dumps(dict(translate=f'gnomon.floor{k}',**kw))
EL=lambda k,s='floor':'execute in gnomon:tower '
tell=lambda sel,key,ru,en,color='gray':f'tellraw {sel} '+tr(key,ru,en,color=color)
def titl(sel,t,s=None): return ([f'title {sel} subtitle {s}'] if s else [f'title {sel} subtitle ""'])+[f'title {sel} title {t}']
rnd=lambda v,a,b:f'execute store result score {v} gn.v run random value {a}..{b}'

# ---------------- core
OBJ=[('gn.v','dummy'),('gn.t','dummy'),('gn.use','minecraft.used:minecraft.carrot_on_a_stick'),('gn.die','deathCount'),('gn.sneak','dummy')]+[('gn.'+n,'dummy') for n in 'id in floor best play part done to tmp cp fall cd got wait talk fate'.split()]
fn('load',*[f'scoreboard objectives add {n} {c}' for n,c in OBJ],*[f'scoreboard players set #c{n} gn.v {n}' for n in(2,4,5,10,15,20,25,40,100)],
 'execute unless score #b gn.v matches 0.. run scoreboard players set #b gn.v 0','execute unless score #id gn.v matches 0.. run scoreboard players set #id gn.v 0',
 *[f'bossbar add gnomon:f{k} {fl(k)}' for k in range(1,11)],*[f'bossbar set gnomon:f{k} color {c}' for k,c in zip(range(1,11),'yellow blue white pink white purple purple green yellow red'.split())],
 *[f'execute unless score #s{k} gn.v matches 0.. run scoreboard players set #s{k} gn.v 0' for k in range(1,11)])
fn('tick','scoreboard players add #clock gn.v 1','scoreboard players operation #m4 gn.v = #clock gn.v','scoreboard players operation #m4 gn.v %= #c4 gn.v','scoreboard players operation #m20 gn.v = #clock gn.v','scoreboard players operation #m20 gn.v %= #c20 gn.v',
 'execute as @a[scores={gn.use=1..}] at @s run function gnomon:item/use','scoreboard players remove @a[scores={gn.cd=1..}] gn.cd 1',
 'execute as @a[scores={gn.die=1..}] run function gnomon:player/died','execute as @a[scores={gn.in=1}] at @s unless dimension gnomon:tower run function gnomon:player/lost',
 'execute if score #b gn.v matches 1..99 in gnomon:tower run function gnomon:build/step','execute in gnomon:tower if entity @a[distance=0..] run function gnomon:tower_tick',
 'execute if score #m20 gn.v matches 0 run function gnomon:second')
fn('second','execute as @a unless score @s gn.got matches 1 at @s if dimension minecraft:overworld if predicate gnomon:star_night run function gnomon:player/chosen',
 'execute as @a[scores={gn.fate=1}] run attribute @s minecraft:generic.max_health modifier add gnomon:heir 4 add_value','execute as @a[scores={gn.fate=2}] run attribute @s minecraft:generic.movement_speed modifier add gnomon:free 0.1 add_multiplied_base',
 'execute as @a if items entity @s armor.head minecraft:golden_helmet[minecraft:custom_data~{gnomon:"crown"}] run function gnomon:item/crown')
fn('item/crown','effect give @s minecraft:night_vision 15 0 true','effect give @s minecraft:fire_resistance 3 0 true')
fn('player/chosen','scoreboard players set @s gn.got 1',f'give @s {ITEMS["invite"]}','particle minecraft:end_rod ~ ~6 ~ 0.1 6 0.1 0.02 150','particle minecraft:firework ~ ~0.3 ~ 0.5 0.2 0.5 0.1 40','playsound minecraft:block.amethyst_block.chime master @s ~ ~ ~ 2 0.6','playsound minecraft:entity.firework_rocket.twinkle master @s ~ ~ ~ 1 0.7',
 tell('@s','chosen1','С неба упала звезда. Внутри неё — письмо с вашим именем.','A star fell from the sky. Inside it is a letter with your name.','gold'),tell('@s','chosen2','Возьмите приглашение в руку и нажмите ПКМ.','Hold the invitation and right-click.'))
fn('tower_tick',*[f'execute if score #s{k} gn.v matches 1.. positioned 0.5 {B(k)} 0.5 run function gnomon:f{k}/run' for k in range(1,11)],
 'execute as @e[type=item_display,tag=gn.circ] at @s run function gnomon:lib/circ','execute as @e[type=item_display,tag=gn.wave] at @s run function gnomon:lib/wave','execute as @e[type=item_display,tag=gn.beam] at @s run function gnomon:lib/beam',
 'execute as @e[type=item_display,tag=gn.spin] at @s if entity @a[distance=..50] run tp @s ~ ~ ~ ~4 ~',
 'execute if score #m4 gn.v matches 0 as @e[type=interaction,tag=gn.btn] if data entity @s interaction run function gnomon:btn/press','execute if score #m4 gn.v matches 1 as @a[scores={gn.in=1},distance=0..] at @s run function gnomon:player/guard')
# ---------------- build
btn=[('up',-7,'up',('Лифт вверх','Lift up'),range(0,11)),('start',0,'gong',('Начать испытание','Begin the trial'),range(1,11)),('down',7,'down',('Лифт вниз','Lift down'),range(1,12)),('exit',12,'door',('Покинуть Башню','Leave the Tower'),range(0,12))]
fn('build/begin','scoreboard players set #b gn.v 1','execute in gnomon:tower run forceload add -32 -32 31 31')
cond=' '.join(f'if loaded {x*16+8} 64 {z*16+8}' for x in range(-2,2) for z in range(-2,2))
fn('build/step','title @a[scores={gn.wait=1}] actionbar '+tr('waking','Башня просыпается…','The Tower is waking...',color='gold'),f'execute if score #b gn.v matches 1 unless score #ld gn.v matches 1 {cond} run scoreboard players set #ld gn.v 1',
 'execute if score #ld gn.v matches 1 run scoreboard players add #b gn.v 1',*[f'execute if score #b gn.v matches {5+k*5} run function gnomon:build/f{k}' for k in range(12)],'execute if score #b gn.v matches 70 run function gnomon:build/finish')
for k in range(12):
    y=B(k);L=[f'execute if score #b gn.v matches 0..100 run kill @e[tag=gn.perm{k}]',f'place template gnomon:f{k} -29 {y-4} -29']
    for n,x,m,(ru,en),fs in btn:
        if k in fs: 
            zz=20 if n=='start' else 21
            L+=[f'execute positioned {x}.5 {y} {zz}.5 run summon interaction ~ ~ ~ {{width:1.8f,height:2.2f,response:1b,Tags:["gn.btn","gn.b_{n}","gn.perm","gn.perm{k}"]}}',f'execute positioned {x}.5 {y+1.2} {zz}.5 run summon '+disp(m,['gn.perm',f'gn.perm{k}','gn.spin'],1.1,'teleport_duration:2'),
              f"execute positioned {x}.5 {y+2.4} {zz}.5 run summon text_display ~ ~ ~ {{alignment:\"center\",billboard:\"vertical\",Tags:[\"gn.perm\",\"gn.perm{k}\"],text:'{tr('btn.'+n,ru,en,color='gold')}',background:1073741824}}"]
    L.append(f"execute positioned 0.5 {y+5.2} {'19.5' if k else '14.5'} run summon text_display ~ ~ ~ {{alignment:\"center\",billboard:\"vertical\",Tags:[\"gn.perm\",\"gn.perm{k}\"],text:'{fl(k,color='yellow',bold=True)}',transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[2f,2f,2f]}},background:0}}")
    if k<11:
        for i in range(8):
            a=i*2.4;r=6+2*i;L.append(f'execute positioned {r*math.sin(a):.1f} {y+27+i%4*2} {-r*math.cos(a)*.8:.1f} run summon '+disp('star',['gn.perm',f'gn.perm{k}','gn.spin'],2+i%3,'teleport_duration:2'))
    fn(f'build/f{k}',*L)
npc=lambda k,x,z:[f'execute positioned {x} {B(k)} {z} run summon interaction ~ ~ ~ {{width:1.2f,height:2.2f,response:1b,Tags:["gn.btn","gn.b_npc","gn.perm","gn.perm{k}"]}}',f'execute positioned {x} {B(k)} {z} run summon '+disp('keeper',['gn.perm',f'gn.perm{k}'],.9,light=False,y=1.35),
  f"execute positioned {x} {B(k)+2.7} {z} run summon text_display ~ ~ ~ {{alignment:\"center\",billboard:\"vertical\",Tags:[\"gn.perm\",\"gn.perm{k}\"],text:'{tr('npc','Фитиль, смотритель','Wick, the keeper',color='gold')}'}}"]
F['build/f0']+=npc(0,0.5,16.5)
def pedestal(n,x,m,ru,en):
    z=-15.5;y=B(11)+1
    return [f'execute positioned {x} {y} {z} run summon interaction ~ ~ ~ {{width:1.6f,height:2.4f,response:1b,Tags:["gn.btn","gn.b_{n}","gn.perm","gn.perm11"]}}',f'execute positioned {x} {y+1.2} {z} run summon '+disp(m,['gn.perm','gn.perm11','gn.spin'],1.2,'teleport_duration:2'),f"execute positioned {x} {y+2.7} {z} run summon text_display ~ ~ ~ {{alignment:\"center\",billboard:\"vertical\",Tags:[\"gn.perm\",\"gn.perm11\"],text:'{tr('btn.'+n,ru,en,color='aqua')}'}}"]
F['build/f11']+=npc(11,4.5,18.5)+pedestal('heir',-1.5,'sun_true','Стать наследником Солнца','Become heir of the Sun')+pedestal('free',2.5,'star','Погасить ложные звёзды','Put out the false stars')
fn('build/finish','scoreboard players set #b gn.v 100','scoreboard players set #ld gn.v 0','execute as @a[scores={gn.wait=1}] at @s run function gnomon:player/enter')
fn('admin/rebuild',*[f'execute if score #s{k} gn.v matches 1.. run function gnomon:f{k}/end' for k in range(1,11)],'scoreboard players set #ld gn.v 0','function gnomon:build/begin')
fn('admin/invite',f'give @s {ITEMS["invite"]}')
fn('admin/unlock_all','scoreboard players set @s gn.best 10','tellraw @s '+tr('unlocked','Все этажи открыты.','All floors unlocked.'))
# ---------------- player
fn('player/request','execute if score #b gn.v matches 100 run return run function gnomon:player/enter','scoreboard players set @s gn.wait 1','execute if score #b gn.v matches 0 run function gnomon:build/begin')
fn('player/enter','scoreboard players set @s gn.wait 0','execute if score @s gn.in matches 1 run return 0','execute unless score @s gn.id matches 1.. run function gnomon:player/newid','execute unless score @s gn.best matches 0.. run scoreboard players set @s gn.best 0','execute unless score @s gn.talk matches 0.. run scoreboard players set @s gn.talk 0',
 'execute store result storage gnomon:tmp id int 1 run scoreboard players get @s gn.id','function gnomon:player/save with storage gnomon:tmp','scoreboard players set @s gn.got 1','scoreboard players set @s gn.play 0','ride @s dismount','playsound minecraft:block.bell.resonate master @s ~ ~ ~ 1 0.6','function gnomon:go/f0','scoreboard players set @s gn.in 1','advancement grant @s only gnomon:root',tell('@s','hint','Поговорите с Фитилём (ПКМ), затем нажмите на лифт.','Talk to Wick (right-click), then use the lift.'))
fn('player/newid','scoreboard players add #id gn.v 1','scoreboard players operation @s gn.id = #id gn.v')
fn('player/save','$data modify storage gnomon:players p$(id) set value {}',*[f'$data modify storage gnomon:players p$(id).{a} set from entity @s {b}' for a,b in dict(x='Pos[0]',y='Pos[1]',z='Pos[2]',dim='Dimension',gm='playerGameType',sx='SpawnX',sy='SpawnY',sz='SpawnZ',sd='SpawnDimension').items()])
fn('player/restore','scoreboard players set @s gn.in 0','scoreboard players set @s gn.floor -1','scoreboard players set @s gn.play 0','scoreboard players set @s gn.part 0','scoreboard players set @s gn.done 0','data remove storage gnomon:tmp r','execute store result storage gnomon:tmp id int 1 run scoreboard players get @s gn.id','function gnomon:player/load with storage gnomon:tmp',
 *[f'execute if data storage gnomon:tmp r{{gm:{i}}} run gamemode {m} @s' for i,m in enumerate('survival creative adventure spectator'.split())],
 'execute if data storage gnomon:tmp r.sx run function gnomon:player/respawn_old with storage gnomon:tmp r','execute unless data storage gnomon:tmp r.sx run function gnomon:player/respawn_new with storage gnomon:tmp r')
fn('player/load','$data modify storage gnomon:tmp r set from storage gnomon:players p$(id)')
fn('player/respawn_old','$execute in $(sd) run spawnpoint @s $(sx) $(sy) $(sz)');fn('player/respawn_new','$execute in $(dim) positioned $(x) $(y) $(z) run spawnpoint @s ~ ~ ~')
fn('player/leave','function gnomon:player/restore','function gnomon:player/back with storage gnomon:tmp r','effect clear @s minecraft:resistance')
fn('player/back','$execute in $(dim) run tp @s $(x) $(y) $(z)');fn('player/lost','function gnomon:player/restore')
fn('player/died','scoreboard players set @s gn.die 0','execute unless score @s gn.in matches 1 run return 0','scoreboard players set @s gn.play 0',*[f'execute if score @s gn.floor matches {k} in gnomon:tower positioned -28 {B(k)-3} -28 run tp @e[type=#gnomon:drops,dx=56,dy=45,dz=44] 3.5 {B(k)} 24.5' for k in range(1,11)],tell('@s','died','Вещи ждут вас в вестибюле этажа.','Your items are waiting in the floor lobby.'))
fn('player/guard',*[f'execute if score @s gn.floor matches {k} unless entity @s[y={B(k)-6},dy=60] run function gnomon:player/resettle' for k in range(12)],*[f'execute if score @s gn.floor matches {k} if score @s gn.play matches 1 if score #s{k} gn.v matches 0 run function gnomon:go/f{k}' for k in range(1,11)],'execute if score @s gn.floor matches 2 run kill @e[type=ender_pearl,distance=..60]','execute if score @s gn.floor matches 8 run kill @e[type=ender_pearl,distance=..60]')
fn('player/resettle','scoreboard players operation @s gn.to = @s gn.floor','function gnomon:go/any')
fn('go/any',*[f'execute if score @s gn.to matches {k} run return run function gnomon:go/f{k}' for k in range(12)])
for k in range(12):
    fn(f'go/f{k}',f'scoreboard players set @s gn.floor {k}','scoreboard players set @s gn.play 0','gamemode adventure @s[gamemode=!creative,gamemode=!spectator]',f'execute in gnomon:tower run tp @s 0.5 {B(k)} 23.5 180 0',f'execute in gnomon:tower run spawnpoint @s 0 {B(k)} 23','title @s times 5 45 10',f'title @s subtitle '+tr(f'num{k}',f'Этаж {k}' if k<11 else 'Вершина',f'Floor {k}' if k<11 else 'The summit',color='gray'),f'title @s title {fl(k,color="gold")}',f'execute in gnomon:tower positioned 0.5 {B(k)} 23.5 run playsound minecraft:block.beacon.activate master @s ~ ~ ~ 0.7 1.4')
F['go/f11']+=['advancement grant @s only gnomon:summit',tell('@s','summit','Над вами — небо. Без цепей. Звёзды здесь никто не зажигал.','Above you is the sky. No chains. No one lit these stars.','aqua')]
# ---------------- buttons
fn('btn/press',*[f'execute if entity @s[tag=gn.b_{n}] on target run function gnomon:btn/{n}' for n in('up','start','down','exit','npc','heir','free')],'data remove entity @s interaction')
busy='execute if score @s gn.play matches 1 run return 0'
fn('btn/up',busy,'scoreboard players operation @s gn.to = @s gn.best','scoreboard players add @s gn.to 1','scoreboard players operation @s gn.tmp = @s gn.floor','scoreboard players add @s gn.tmp 1','execute unless score @s gn.floor matches 0 run scoreboard players operation @s gn.to < @s gn.tmp','execute if score @s gn.to <= @s gn.floor run return run tellraw @s '+tr('locked','Лифт не движется. Сначала пройдите испытание этого этажа.','The lift will not move. Pass the trial of this floor first.',color='red'),'function gnomon:go/any')
fn('btn/down',busy,'scoreboard players operation @s gn.to = @s gn.floor','scoreboard players remove @s gn.to 1','function gnomon:go/any');fn('btn/exit',busy,'function gnomon:player/leave')
fn('btn/start',*[f'execute if score @s gn.floor matches {k} run function gnomon:f{k}/try' for k in range(1,11)])
TALK=[('Ещё один восходящий. Я Фитиль. Я зажигаю тут лампы… то есть, э-э, слежу за порядком.','Another climber. I am Wick. I light the lamps here... that is, I keep things tidy.'),('Башня зовётся Гномон — стрелка солнечных часов. Десять этажей, десять испытаний.','The Tower is called the Gnomon, the hand of a sundial. Ten floors, ten trials.'),('Говорят, на вершине исполнится то, ради чего вы поднялись. Говорят. Оттуда не возвращались.','They say that whatever you climbed for is granted at the top. They say. No one has come back.'),('Правит здесь Гелиарх, Король-Полдень. Три его дочери, Принцессы Солнца, носят по искре его света.','Heliarch, the Noon King, rules here. His three daughters, the Princesses of the Sun, each carry a spark of his light.'),('Зара — рассвет, Веспера — закат, Элиада — полдень. Победите принцессу, и она отдаст свой клинок.','Zara is dawn, Vespera is dusk, Eliada is noon. Defeat a princess and she will yield her blade.'),('И не разглядывайте звёзды слишком долго. Просто… не надо. Удачи!','And do not stare at the stars for too long. Just... do not. Good luck!')]
NP=lambda i,ru,en:'tellraw @s ["",{"translate":"gnomon.npc","color":"gold"},{"text":": "},%s]'%tr(f'talk{i}',ru,en,color='white')
fn('btn/npc','playsound minecraft:block.lantern.place master @s ~ ~ ~ 1 1.3','execute if score @s gn.floor matches 11 run return run '+NP(99,'Значит, они всё-таки есть… Сорок лет я вешал лампы и думал, что выдумал настоящие. Спасибо.','So they do exist... Forty years I hung lamps and thought I had imagined the real ones. Thank you.'),*[f'execute if score @s gn.talk matches {i} run '+NP(i,*t) for i,t in enumerate(TALK)],'scoreboard players add @s gn.talk 1',f'execute if score @s gn.talk matches {len(TALK)}.. run scoreboard players set @s gn.talk 0')
fated='execute if score @s gn.fate matches 1.. run return run tellraw @s '+tr('fated','Вы уже сделали выбор.','You have already chosen.',color='gray')
fn('btn/heir',fated,'scoreboard players set @s gn.fate 1','advancement grant @s only gnomon:heir','particle minecraft:end_rod ~ ~1 ~ 0.5 1 0.5 0.2 100','playsound minecraft:ui.toast.challenge_complete master @a[scores={gn.in=1}] ~ ~ ~ 1 0.8','tellraw @a [{"selector":"@s","color":"gold"},{"text":" "},%s]'%tr('heir','принимает свет Гелиарха: +2 сердца навсегда.','accepts the light of Heliarch: +2 hearts forever.',color='yellow'))
fn('btn/free',fated,'scoreboard players set @s gn.fate 2','advancement grant @s only gnomon:free',f'give @s {ITEMS["sky"]}','particle minecraft:smoke ~ ~1 ~ 0.5 1 0.5 0.1 100','playsound minecraft:block.beacon.deactivate master @a[scores={gn.in=1}] ~ ~ ~ 1 0.6','tellraw @a [{"selector":"@s","color":"aqua"},{"text":" "},%s]'%tr('free','гасит ложные звёзды: +10% скорости навсегда.','puts out the false stars: +10% speed forever.',color='white'))
# ---------------- items
held=lambda t:'execute if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{gnomon:"%s"}]'%t
fn('item/use','scoreboard players set @s gn.use 0',held('invite')+' run return run function gnomon:item/invite','execute if score @s gn.cd matches 1.. run return 0',*[held(t)+f' run return run function gnomon:item/{t}' for t in('dawn','dusk','noon','sky')])
fn('item/invite','execute unless score @s gn.in matches 1 run return run function gnomon:player/request','execute if score @s gn.play matches 1 run return 0','execute if predicate gnomon:sneaking run return run function gnomon:player/leave',tell('@s','leavehint','Присядьте и нажмите ПКМ, чтобы покинуть Башню.','Sneak and right-click to leave the Tower.'))
fn('item/dawn','scoreboard players set @s gn.cd 60','tag @s add gn.caster','scoreboard players set #ray gn.v 48','playsound minecraft:entity.blaze.shoot player @a ~ ~ ~ 0.7 1.6','execute anchored eyes positioned ^ ^ ^1 run function gnomon:item/dawn_ray','tag @s remove gn.caster')
fn('item/dawn_ray','particle minecraft:dust{color:[1.0,0.6,0.4],scale:1.3} ~ ~ ~ 0.05 0.05 0.05 0 2 force','execute positioned ~ ~-0.9 ~ as @e[distance=..1.5,type=!#gnomon:immune] run damage @s 10 minecraft:indirect_magic by @a[tag=gn.caster,limit=1]','scoreboard players remove #ray gn.v 1','execute if score #ray gn.v matches 1.. positioned ^ ^ ^0.5 if block ~ ~ ~ #gnomon:open run function gnomon:item/dawn_ray')
fn('item/dusk','execute if score @s gn.play matches 1 if score @s gn.floor matches 2 run return run function gnomon:item/blocked','execute if score @s gn.play matches 1 if score @s gn.floor matches 8 run return run function gnomon:item/blocked','scoreboard players set @s gn.cd 100','particle minecraft:witch ~ ~1 ~ 0.3 0.6 0.3 0.1 40','scoreboard players set #ray gn.v 16','execute rotated ~ 0 run function gnomon:item/dusk_step','execute at @s run particle minecraft:witch ~ ~1 ~ 0.3 0.6 0.3 0.1 40','execute at @s run playsound minecraft:entity.enderman.teleport player @a ~ ~ ~ 0.7 1.3','effect give @s minecraft:speed 2 1 true')
fn('item/blocked','title @s actionbar '+tr('blocked','Башня не пускает тень сквозь это испытание.','The Tower bars the shadow step in this trial.',color='red'))
fn('item/dusk_step','scoreboard players remove #ray gn.v 1','execute if score #ray gn.v matches 0.. positioned ^ ^ ^0.5 if block ~ ~ ~ #gnomon:open if block ~ ~1 ~ #gnomon:open run return run function gnomon:item/dusk_step','tp @s ~ ~ ~')
fn('item/noon','scoreboard players set @s gn.cd 240','tag @s add gn.caster','particle minecraft:flash ~ ~1 ~','particle minecraft:end_rod ~ ~0.5 ~ 2.5 0.4 2.5 0.15 120','playsound minecraft:item.trident.thunder player @a ~ ~ ~ 0.5 1.8','execute as @e[distance=..6,type=!#gnomon:immune] run damage @s 14 minecraft:indirect_magic by @a[tag=gn.caster,limit=1]','effect give @s minecraft:instant_health 1 0 true','effect give @s minecraft:regeneration 5 1 true','tag @s remove gn.caster')
fn('item/sky','scoreboard players set @s gn.cd 100','effect give @s minecraft:slow_falling 20 0','effect give @s minecraft:jump_boost 20 2','playsound minecraft:block.amethyst_block.chime player @a ~ ~ ~ 1 1.5')
# ---------------- shared attacks
fn('lib/circ','scoreboard players add @s gn.t 1','execute if score @s gn.t matches 28.. run function gnomon:lib/boom')
fn('lib/boom','particle minecraft:flame ~ ~0.3 ~ 1.3 0.2 1.3 0.05 60','particle minecraft:lava ~ ~0.3 ~ 1 0.2 1 0 12','particle minecraft:flash ~ ~0.6 ~','playsound minecraft:entity.generic.explode hostile @a ~ ~ ~ 0.6 1.5','execute as @a[distance=..3,scores={gn.play=1}] run damage @s 8 gnomon:sunfire','kill @s')
fn('lib/wave','scoreboard players add @s gn.t 1','execute if score @s gn.t matches 2 run data merge entity @s {start_interpolation:0,interpolation_duration:48,transformation:{scale:[14.4f,1f,14.4f]}}',*[f'execute if score @s gn.t matches {t} as @a[distance={max(0,(t-2)*.45-.7):.2f}..{(t-2)*.45+.7:.2f},scores={{gn.play=1}},nbt={{OnGround:1b}}] run damage @s 8 gnomon:sunfire' for t in range(8,51)],'execute if score @s gn.t matches 52.. run kill @s')
fn('lib/beam','scoreboard players add @s gn.t 1','execute if score @s gn.t matches 25.. run tp @s ~ ~ ~ ~0.7 0','execute if score @s gn.t matches 25.. if score #m4 gn.v matches 0 at @s positioned ~ ~-1 ~ run function gnomon:lib/beam_hit','execute if score @s gn.t matches 225.. run kill @s')
fn('lib/beam_hit',*[f'execute positioned ^ ^ ^{i} as @a[distance=..1.2,scores={{gn.play=1}}] run damage @s 6 gnomon:sunfire' for i in range(2,22,2)])
fn('lib/sethp','$attribute @s minecraft:generic.max_health base set $(hp)','$data merge entity @s {Health:$(hp)f}')
fn('lib/count','scoreboard players set #x gn.v 0')
# ---------------- mobs
def zombie(k,hp=20,spd=.27,dmg=4,extra='',tags=''):
    return f'zombie ~ ~ ~ {{Tags:["gn.e{k}","gn.mob{k}","gn.new"{tags}],PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",{attrs(hp=hp,spd=spd,dmg=dmg,fol=48,rein=0)},Health:{hp}f,ArmorItems:[{{}},{{}},{{}},{{id:"minecraft:carrot_on_a_stick",count:1,components:{{"minecraft:custom_model_data":{CMD["mask"]}}}}}],ArmorDropChances:[0f,0f,0f,0f],HandDropChances:[0f,0f],CustomName:\'{tr("mob.shade","Тень","Shade")}\'{extra}}}'
def skel(k): return f'skeleton ~ ~ ~ {{Tags:["gn.e{k}","gn.mob{k}","gn.new"],PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:"minecraft:empty",{attrs(hp=16,spd=.25,fol=48)},Health:16f,HandItems:[{{id:"minecraft:bow",count:1}},{{}}],ArmorItems:[{{}},{{}},{{}},{{id:"minecraft:carrot_on_a_stick",count:1,components:{{"minecraft:custom_model_data":{CMD["mask"]}}}}}],ArmorDropChances:[0f,0f,0f,0f],HandDropChances:[0f,0f],CustomName:\'{tr("mob.archer","Тень-стрелок","Shade Archer")}\'}}'
def scatter(k,r=15): return [f'spreadplayers 0.5 0.5 3 {r} under {B(k)+7} false @e[tag=gn.new]','execute at @e[tag=gn.new] run particle minecraft:large_smoke ~ ~1 ~ 0.3 0.6 0.3 0.02 20','tag @e[tag=gn.new] remove gn.new']
# ---------------- floor engine
ENT=dict(iva=('Ива Четырёх Сезонов','Iva of the Four Seasons'),mara=('Мара Чернильная','Mara the Inkbound'),tidan=('Тидан, Голос Прилива','Tidan, Voice of the Tide'),goran=('Горан, литейщик колоколов','Goran the Bell Founder'),colossus=('Бронзовый Колосс','The Bronze Colossus'),scorpion=('Часожал','Hourstinger'),dragon=('Умбра, Дракон Затмения','Umbra, the Eclipse Dragon'))
for _k,(_r,_e) in ENT.items(): RU['entity.gnomon.'+_k]=_r;EN['entity.gnomon.'+_k]=_e;RU[f'item.gnomon.{_k}_spawn_egg']='Яйцо призыва: '+_r;EN[f'item.gnomon.{_k}_spawn_egg']=_e+' Spawn Egg'
RU['itemGroup.gnomon']='Гномон';EN['itemGroup.gnomon']='Gnomon'
GSUB=dict(scorpion=('В его хвосте кончается ваше время','Your time runs out in its tail'),iva=('Один клинок, четыре времени года','One blade, four seasons'),mara=('Чернила помнят каждое имя','The ink remembers every name'),tidan=('Прилив не спрашивает разрешения','The tide asks no permission'),goran=('Он отлил колокол для себя','He cast the last bell for himself'),dragon=('Тень, что проглотила солнце','The shadow that swallowed the sun'))
GUARD={1:'scorpion',3:'iva',5:'mara',6:'tidan',9:'goran',10:'dragon'}
START={8:(0.5,B(8)+6,14.5)}
def floor(k,begin,trial,time=None,solo=False):
    y=B(k);pl=P%k;al=ALL%k;sx,sy,sz=START.get(k,(0.5,y,12.5))
    fn(f'f{k}/try',f'execute if score #s{k} gn.v matches 1.. run return run tellraw @s '+tr('busy','Испытание уже идёт. Дождитесь конца.','A trial is already running. Wait for it to end.',color='red'),'execute store result score #dif gn.v run difficulty','execute if score #dif gn.v matches 0 run return run tellraw @s '+tr('peace','На мирной сложности тени не приходят. Включите лёгкую или выше.','Shades do not come on Peaceful. Set difficulty to Easy or higher.',color='red'),f'function gnomon:f{k}/start')
    fn(f'f{k}/start',f'scoreboard players set #s{k} gn.v 1',f'scoreboard players set #t{k} gn.v 0',f'execute in gnomon:tower run kill @e[tag=gn.e{k}]',*[f'scoreboard players set {al} gn.{a} {b}' for a,b in dict(play=1,part=1,done=0,cp=0,fall=0).items()],f'execute in gnomon:tower run tp {al} {sx} {sy} {sz} 180 0',f'effect give {al} minecraft:instant_health 1 3 true',f'effect give {al} minecraft:saturation 2 3 true',f'title {al} times 5 50 5',*titl(al,fl(k,color='gold'),tr(f'rule{k}',*RULE[k],color='yellow')),f'tellraw {al} '+json.dumps(dict(translate=f'gnomon.rule{k}',color='yellow')),f'execute as {al} at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.6',f'bossbar set gnomon:f{k} players {al}',f'bossbar set gnomon:f{k} visible true',f'bossbar set gnomon:f{k} name {fl(k)}')
    fn(f'f{k}/run',f'scoreboard players add #t{k} gn.v 1',f'execute if score #m20 gn.v matches 0 run bossbar set gnomon:f{k} players {al}',f'execute unless entity {pl} run return run function gnomon:f{k}/end',f'execute if score #s{k} gn.v matches 1 if score #t{k} gn.v matches 70.. run return run function gnomon:f{k}/begin',f'execute if score #s{k} gn.v matches 2 run return run function gnomon:f{k}/trial',*([f'execute if score #s{k} gn.v matches 3 run function gnomon:f{k}/duel'] if k in GUARD else []))
    fn(f'f{k}/begin',f'scoreboard players set #s{k} gn.v 2',f'scoreboard players set #t{k} gn.v 0',f'execute store result score #n{k} gn.v if entity {pl}',*begin)
    fn(f'f{k}/trial',*trial,*([f'execute if score #t{k} gn.v matches {time}.. run return run function gnomon:f{k}/end'] if time else []))
    if k in GUARD:
        fn(f'f{k}/guardian',f'scoreboard players set #s{k} gn.v 3',f'scoreboard players set #t{k} gn.v 0',f'scoreboard players set #g{k} gn.v 0',f'kill @e[tag=gn.e{k}]',f'bossbar set gnomon:f{k} visible false',f'effect give {pl} minecraft:instant_health 1 3 true',f'effect clear {pl} minecraft:darkness',f'execute as {pl} at @s run playsound minecraft:block.end_portal.spawn master @s ~ ~ ~ 0.6 0.7')
        fn(f'f{k}/duel',f'execute if score #t{k} gn.v matches 30 positioned 0.5 {y} -8.5 run summon gnomon:{GUARD[k]} ~ ~ ~ {{Tags:["gn.e{k}","gn.guard{k}"]}}',f'execute if score #t{k} gn.v matches 30 run title {al} times 5 50 10',f'execute if score #t{k} gn.v matches 30 run title {al} subtitle '+tr('sub.'+GUARD[k],*GSUB[GUARD[k]],color='gray'),f'execute if score #t{k} gn.v matches 30 run title {al} title '+json.dumps(dict(translate='entity.gnomon.'+GUARD[k],color='gold')),f'execute if score #t{k} gn.v matches 40.. unless entity @e[tag=gn.guard{k}] run scoreboard players add #g{k} gn.v 1',f'execute if score #g{k} gn.v matches 80.. run function gnomon:f{k}/win')
    fn(f'f{k}/win',f'execute as @a[scores={{gn.floor={k},gn.part=1}},nbt=!{{Health:0.0f}}] at @s run function gnomon:f{k}/pass',f'function gnomon:f{k}/end')
    fn(f'f{k}/pass','scoreboard players set @s gn.part 0','scoreboard players set @s gn.done 1',*titl('@s',tr('pass','Испытание пройдено','Trial passed',color='green'),tr('pass2','Лифт вверх открыт','The lift up is open',color='gray')),'playsound minecraft:ui.toast.challenge_complete master @s ~ ~ ~ 0.8 1.2',f'execute if score @s gn.best matches ..{k-1} run function gnomon:f{k}/first','experience add @s %d points'%(20+k*10))
    fn(f'f{k}/end',*titl(f'@a[scores={{gn.floor={k},gn.part=1}}]',tr('fail','Испытание провалено','Trial failed',color='red'),tr('fail2','Башня терпелива. Попробуйте снова','The Tower is patient. Try again',color='gray')),f'execute in gnomon:tower run kill @e[tag=gn.e{k}]',f'bossbar set gnomon:f{k} visible false',f'scoreboard players set #s{k} gn.v 0',f'execute in gnomon:tower run tp {pl} 0.5 {y} 23.5 180 0',f'effect clear {pl} minecraft:darkness',*[f'scoreboard players set {al} gn.{a} 0' for a in('part','done','play')])
    give={1:['give @s minecraft:golden_apple 2','give @s minecraft:arrow 32'],2:['give @s minecraft:ender_pearl 4'],3:['give @s minecraft:clock','give @s minecraft:diamond 2'],4:[f'give @s {ITEMS["dawn"]}'],5:['give @s minecraft:golden_apple 3'],6:['give @s minecraft:amethyst_shard 16','give @s minecraft:diamond 4'],7:[f'give @s {ITEMS["dusk"]}'],8:['give @s minecraft:enchanted_golden_apple'],9:[f'give @s {ITEMS["noon"]}'],10:[f'give @s {ITEMS["crown"]}','give @s minecraft:nether_star']}[k]
    fn(f'f{k}/first',f'scoreboard players set @s gn.best {k}',f'advancement grant @s only gnomon:floor{k}','tellraw @s '+tr(f'story{k}',*STORY[k],color='light_purple',italic=True),*give)
every=lambda k,n,cmd,r='':[f'scoreboard players operation #m gn.v = #t{k} gn.v',f'scoreboard players operation #m gn.v %= #c{n} gn.v',f'execute if score #m gn.v matches 0 {r}run {cmd}']
def bartime(k,total): return [f'execute store result bossbar gnomon:f{k} value run scoreboard players get #t{k} gn.v']
def solo_done(k): return f'execute at @s run function gnomon:f{k}/solo'
def mksolo(k): fn(f'f{k}/solo',f'function gnomon:f{k}/pass','scoreboard players set @s gn.play 0',f'tp @s 0.5 {B(k)} 23.5 180 0')
# F1
def loopn(n,v): return [f'execute if score #n{v} gn.v matches {i}.. run function gnomon:f{v}/{n}' for i in range(1,5)]
fn('f1/z','summon '+zombie(1));fn('f1/s','summon '+skel(1))
for w in(1,2,3): fn(f'f1/w{w}',*(['summon '+zombie(1)]*(w+1)),*(['summon '+skel(1)]*(w-1)),*loopn('z',1),*(loopn('s',1) if w>1 else []),*scatter(1),f'title {P%1} actionbar '+tr(f'wave{w}',f'Волна {w} из 3',f'Wave {w} of 3',color='gold'),f'execute as {P%1} at @s run playsound minecraft:entity.wither.ambient hostile @s ~ ~ ~ 0.4 1.6')
fn('f1/next','scoreboard players add #w1 gn.v 1','execute if score #w1 gn.v matches 4.. run return run function gnomon:f1/guardian',*[f'execute if score #w1 gn.v matches {w} run function gnomon:f1/w{w}' for w in(1,2,3)],'execute store result score #mx1 gn.v if entity @e[tag=gn.mob1]','execute store result bossbar gnomon:f1 max run scoreboard players get #mx1 gn.v')
floor(1,['scoreboard players set #w1 gn.v 0','function gnomon:f1/next'],['execute store result score #left1 gn.v if entity @e[tag=gn.mob1]','execute store result bossbar gnomon:f1 value run scoreboard players get #left1 gn.v','execute if score #left1 gn.v matches 0 run function gnomon:f1/next'])
# F2
pts=META['par'];cps=[p for p in pts if p[4]]
y2=B(2);c2=[(p[0]+.5,y2+p[1]+1,p[2]+.5) for p in cps]
mksolo(2)
fn('f2/cp','scoreboard players add @s gn.cp 1','execute if score @s gn.cp matches 3 run return run '+solo_done(2),'title @s actionbar '+tr('cp','Лампа запомнила вас','The lamp remembers you',color='green'),'playsound minecraft:block.note_block.chime master @s ~ ~ ~ 1 1.5')
floor(2,['bossbar set gnomon:f2 max 4800'],bartime(2,4800)+every(2,20,f'effect give {P%2} minecraft:resistance 2 4 true')+[f'execute as @a[scores={{gn.floor=2,gn.play=1,gn.cp={i}}}] positioned {x} {y} {z} if entity @s[distance=..2] at @s run function gnomon:f2/cp' for i,(x,y,z) in enumerate(c2)]+[f'execute as @a[scores={{gn.floor=2,gn.play=1,gn.cp={i+1}}}] at @s if entity @s[y={c2[i][1]-20-1:.0f},dy=17] run tp @s {c2[i][0]} {c2[i][1]} {c2[i][2]}' for i in(0,1)],time=4800)
# F3
y3=B(3);dial=META['dial'];yaw=lambda h:(180+h*30)%360
dur=[150,140,130,120,110,110,100]
fn('f3/round','scoreboard players add #w3 gn.v 1','execute if score #w3 gn.v matches 8.. run return run function gnomon:f3/guardian','kill @e[tag=gn.dial]',rnd('#h',0,11),'scoreboard players operation #h2 gn.v = #h gn.v',rnd('#x',2,5),'scoreboard players operation #h2 gn.v += #x gn.v','scoreboard players operation #h3 gn.v = #h2 gn.v',rnd('#x',2,5),'scoreboard players operation #h3 gn.v += #x gn.v',
 'scoreboard players set #c12 gn.v 12','scoreboard players operation #h2 gn.v %= #c12 gn.v','scoreboard players operation #h3 gn.v %= #c12 gn.v',*[f'execute if score #h gn.v matches {h} run function gnomon:f3/true{h}' for h in range(12)],*[f'execute if score #w3 gn.v matches 3.. if score #h2 gn.v matches {h} run function gnomon:f3/false{h}' for h in range(12)],*[f'execute if score #w3 gn.v matches 5.. if score #h3 gn.v matches {h} run function gnomon:f3/false{h}' for h in range(12)],'execute if score #w3 gn.v matches 6.. run kill @e[tag=gn.shadow]','scoreboard players set #t3 gn.v 0',*[f'execute if score #w3 gn.v matches {i+1} run scoreboard players set #d3 gn.v {d}' for i,d in enumerate(dur)],'execute store result bossbar gnomon:f3 max run scoreboard players get #d3 gn.v',f'execute as {P%3} at @s run playsound minecraft:block.note_block.bell master @s ~ ~ ~ 1 0.8',*[f'execute if score #w3 gn.v matches {i} run title {P%3} actionbar '+tr(f'hour{i}',f'Час {i} из 7',f'Hour {i} of 7',color='gold') for i in range(1,8)])
for h in range(12):
    a=math.radians(h*30+180);sx,sz=15*math.sin(a)+.5,-15*math.cos(a)+.5
    for nme,m in(('true','sun_true'),('false','sun_false')): fn(f'f3/{nme}{h}',f'execute positioned {sx:.2f} {y3+13} {sz:.2f} facing 0.5 {y3} 0.5 rotated ~ 0 run function gnomon:f3/sun_{nme}',f'execute positioned 0.5 {y3+.03} 0.5 rotated {yaw(h)} 0 run function gnomon:f3/shadow')
for nme in('true','false'): fn(f'f3/sun_{nme}','summon '+disp('sun_'+nme,['gn.e3','gn.dial','gn.new'],2.2),'execute as @e[tag=gn.new] run tp @s ~ ~ ~ ~ 20','tag @e[tag=gn.new] remove gn.new')
fn('f3/shadow','summon '+disp('shadow_hand',['gn.e3','gn.dial','gn.shadow','gn.new'],light=False,sc=(3,1,8.6)),'execute as @e[tag=gn.new] run tp @s ~ ~ ~ ~ 0','tag @e[tag=gn.new] remove gn.new')
fn('f3/gong','tag @a remove gn.safe',*[f'execute if score #h gn.v matches {h} positioned {x+.5} {y3} {z+.5} run tag @a[distance=..3.4] add gn.safe' for h,(x,z) in enumerate(dial)],*[f'execute if score #h gn.v matches {h} positioned {x+.5} {y3} {z+.5} run particle minecraft:end_rod ~ ~1 ~ 1 1.5 1 0.05 60' for h,(x,z) in enumerate(dial)],'execute as @a[scores={gn.floor=3,gn.play=1},tag=!gn.safe] at @s run function gnomon:f3/miss',f'execute as {P%3} at @s run playsound minecraft:block.bell.use master @s ~ ~ ~ 2 0.5','function gnomon:f3/round')
fn('f3/miss','particle minecraft:flame ~ ~1 ~ 0.4 0.8 0.4 0.05 40','damage @s 7 gnomon:sunfire')
floor(3,['scoreboard players set #w3 gn.v 0','function gnomon:f3/round'],bartime(3,0)+['execute if score #t3 gn.v >= #d3 gn.v run function gnomon:f3/gong'])
# F5
y5=B(5);AG=[35+18*0+i*29 for i in range(11)]  # yaw 0 = south
AG=[a for a in range(50,311,26)]
fn('f5/spawn',rnd('#x',0,len(AG)-1),*[f'execute if score #x gn.v matches {i} positioned 0.5 {y5+1.2} 0.5 rotated {a} 0 positioned ^ ^ ^21 run function gnomon:f5/moth' for i,a in enumerate(AG)])
fn('f5/moth',f'summon phantom ~ ~ ~ {{Tags:["gn.e5","gn.moth"],NoAI:1b,Size:0,PersistenceRequired:1b,DeathLootTable:"minecraft:empty",{attrs(hp=8)},Health:8f,CustomName:\'{tr("mob.moth","Мотылёк тьмы","Dark Moth")}\'}}','particle minecraft:large_smoke ~ ~ ~ 0.3 0.3 0.3 0.02 12')
fn('f5/move',f'execute facing 0.5 {y5+1.2} 0.5 run tp @s ^ ^ ^0.14 ~ 0',f'execute at @s positioned 0.5 {y5+1.2} 0.5 if entity @s[distance=..1.6] run function gnomon:f5/bite')
fn('f5/bite','scoreboard players remove #hp5 gn.v 10','particle minecraft:large_smoke ~ ~1.5 ~ 0.4 0.6 0.4 0.05 40','playsound minecraft:block.candle.extinguish master @a[distance=..60] ~ ~ ~ 3 0.7','tp @s ~ -200 ~','kill @s')
fn('f5/wave','function gnomon:f5/spawn','execute if score #n5 gn.v matches 2.. run function gnomon:f5/spawn','execute if score #n5 gn.v matches 4.. run function gnomon:f5/spawn')
fn('f5/shade','summon '+zombie(5,14,.25,3),*scatter(5,16))
sp=lambda a,b,n:[f'scoreboard players operation #m gn.v = #t5 gn.v',f'scoreboard players operation #m gn.v %= #c{n} gn.v',f'execute if score #m gn.v matches 0 if score #t5 gn.v matches {a}..{b} run function gnomon:f5/wave']
floor(5,['scoreboard players set #hp5 gn.v 100','bossbar set gnomon:f5 max 100',f'execute positioned 0.5 {y5+1.5} 0.5 run summon '+disp('wick',['gn.e5','gn.lamp'],1)],sp(1,600,40)+sp(601,1200,25)+sp(1201,1740,15)+[f'execute if score #t5 gn.v matches {t} run function gnomon:f5/shade' for t in(400,800,1100,1400)]+['execute as @e[type=phantom,tag=gn.moth] at @s run function gnomon:f5/move','execute store result bossbar gnomon:f5 value run scoreboard players get #hp5 gn.v',f'particle minecraft:flame 0.5 {y5+2.9} 0.5 0.05 0.1 0.05 0.005 1','execute if score #hp5 gn.v matches ..0 run return run function gnomon:f5/end','execute if score #t5 gn.v matches 1800.. run return run function gnomon:f5/guardian']+['scoreboard players set #left gn.v 1800','scoreboard players operation #left gn.v -= #t5 gn.v','scoreboard players operation #left gn.v /= #c20 gn.v','title @a[scores={gn.floor=5}] actionbar [%s,{"score":{"name":"#left","objective":"gn.v"},"color":"white"}]'%tr('dawnin','До рассвета: ','Until dawn: ',color='gold')])
# F6
y6=B(6)
fn('f6/drop',rnd('#x',-16,16),rnd('#z',-17,12),rnd('#y',1,5),'execute store result storage gnomon:tmp x int 1 run scoreboard players get #x gn.v','execute store result storage gnomon:tmp z int 1 run scoreboard players get #z gn.v','execute if score #y gn.v matches 1 run return run function gnomon:f6/black with storage gnomon:tmp','function gnomon:f6/gold with storage gnomon:tmp')
for n,m in(('gold','star'),('black','star_dark')): fn(f'f6/{n}',f'$execute positioned $(x).5 {y6+34} $(z).5 run summon '+disp(m,['gn.e6','gn.fall','gn.'+n],1.5,'teleport_duration:2,Glowing:1b' if n=='black' else 'teleport_duration:2'))
fn('f6/fall','tp @s ~ ~-0.3 ~ ~8 ~','scoreboard players add @s gn.t 1','execute if score @s gn.t matches 112.. run return run function gnomon:f6/miss','execute at @s positioned ~ ~-1 ~ if entity @a[scores={gn.floor=6,gn.play=1},distance=..1.9] run function gnomon:f6/catch')
fn('f6/miss','particle minecraft:poof ~ ~ ~ 0.3 0.1 0.3 0.02 8','kill @s')
fn('f6/catch','execute if entity @s[tag=gn.black] as @a[scores={gn.floor=6,gn.play=1},distance=..1.9] run damage @s 5 gnomon:sunfire','execute if entity @s[tag=gn.black] if score #got6 gn.v matches 1.. run scoreboard players remove #got6 gn.v 1','execute if entity @s[tag=gn.gold] run scoreboard players add #got6 gn.v 1','execute if entity @s[tag=gn.gold] run playsound minecraft:block.amethyst_block.chime master @a[distance=..40] ~ ~ ~ 2 1.6','particle minecraft:end_rod ~ ~1 ~ 0.3 0.3 0.3 0.1 20','kill @s')
fn('f6/tock','function gnomon:f6/drop','execute if score #n6 gn.v matches 3.. run function gnomon:f6/drop')
floor(6,['scoreboard players set #got6 gn.v 0','scoreboard players set #need6 gn.v 14',*[f'execute if score #n6 gn.v matches {i}.. run scoreboard players add #need6 gn.v 6' for i in range(2,7)],'execute store result bossbar gnomon:f6 max run scoreboard players get #need6 gn.v','scoreboard players set #c7 gn.v 7'],every(6,7,'function gnomon:f6/tock')+['execute as @e[type=item_display,tag=gn.fall] at @s run function gnomon:f6/fall','execute store result bossbar gnomon:f6 value run scoreboard players get #got6 gn.v','scoreboard players set #left gn.v 2000','scoreboard players operation #left gn.v -= #t6 gn.v','scoreboard players operation #left gn.v /= #c20 gn.v','title @a[scores={gn.floor=6}] actionbar [%s,{"score":{"name":"#got6","objective":"gn.v"},"color":"white"},{"text":" / "},{"score":{"name":"#need6","objective":"gn.v"}},{"text":"   ⌛ "},{"score":{"name":"#left","objective":"gn.v"}}]'%tr('stars','Звёзды: ','Stars: ',color='gold'),'execute if score #got6 gn.v >= #need6 gn.v run return run function gnomon:f6/guardian'],time=2000)
# F8
y8=B(8);cx=lambda c:-7+3*c;cz=lambda r:8-3*r
mksolo(8)
cell=lambda r,c:f'{cx(c)} {y8+5} {cz(r)} {cx(c)+1} {y8+5} {cz(r)+1}'
fn('f8/path',rnd('#p0',0,4),*[l for r in range(1,8) for l in(f'scoreboard players operation #p{r} gn.v = #p{r-1} gn.v',rnd('#x',-1,1),f'scoreboard players operation #p{r} gn.v += #x gn.v',f'execute if score #p{r} gn.v matches ..-1 run scoreboard players set #p{r} gn.v 1',f'execute if score #p{r} gn.v matches 5.. run scoreboard players set #p{r} gn.v 3')])
fn('f8/show',*[f'fill {cell(r,c)} minecraft:gray_stained_glass' for r in range(8) for c in range(5)],*[f'execute if score #p{r} gn.v matches {c} run fill {cell(r,c)} minecraft:ochre_froglight' for r in range(8) for c in range(5)],f'execute as {P%8} at @s run playsound minecraft:block.beacon.power_select master @s ~ ~ ~ 1 1.2')
fn('f8/hide',*[f'fill {cell(r,c)} minecraft:light_blue_stained_glass' for r in range(8) for c in range(5)],f'fill -7 {y8+6} 10 7 {y8+8} 10 minecraft:air',f'execute as {P%8} at @s run playsound minecraft:block.glass.place master @s ~ ~ ~ 1 0.7',f'title {P%8} actionbar '+tr('go','Идите!','Go!',color='green'))
fn('f8/watch',*[f'execute unless score #p{r} gn.v matches {c} positioned {cx(c)} {y8+6} {cz(r)} if entity @a[dx=1,dy=0,dz=1,scores={{gn.play=1}},nbt={{OnGround:1b}}] run function gnomon:f8/b{r}{c}' for r in range(8) for c in range(5)])
for r in range(8):
    for c in range(5): fn(f'f8/b{r}{c}',f'execute unless block {cx(c)} {y8+5} {cz(r)} minecraft:light_blue_stained_glass run return 0',f'fill {cell(r,c)} minecraft:air',f'particle minecraft:block{{block_state:"minecraft:light_blue_stained_glass"}} {cx(c)+1} {y8+5.5} {cz(r)+1} 0.6 0.3 0.6 0 60','playsound minecraft:block.glass.break master @a[distance=..40] ~ ~ ~ 1.5 0.8')
fn('f8/fell','scoreboard players add @s gn.fall 1',f'tp @s 0.5 {y8+6} 14.5 180 0','execute if score @s gn.fall matches 1 run title @s actionbar '+tr('fall1','Падение 1 из 3','Fall 1 of 3',color='yellow'),'execute if score @s gn.fall matches 2 run title @s actionbar '+tr('fall2','Падение 2 из 3. Последний шанс','Fall 2 of 3. Last chance',color='red'),f'execute if score @s gn.fall matches 3.. run function gnomon:f8/out')
fn('f8/out','scoreboard players set @s gn.play 0','scoreboard players set @s gn.part 0',f'tp @s 0.5 {y8} 23.5 180 0',*titl('@s',json.dumps(dict(translate='gnomon.fail',color='red')),json.dumps(dict(translate='gnomon.fail2',color='gray'))))
floor(8,['bossbar set gnomon:f8 max 2400','function gnomon:f8/path',f'fill -7 {y8+6} 10 7 {y8+8} 10 minecraft:barrier',f'tp {P%8} 0.5 {y8+6} 14.5 180 0','function gnomon:f8/show'],bartime(8,2400)+['execute if score #t8 gn.v matches 110 run function gnomon:f8/hide','execute if score #t8 gn.v matches 112.. run function gnomon:f8/watch',f'execute as {P%8} at @s if entity @s[y={y8-3},dy=4] run function gnomon:f8/fell',f'execute as {P%8} at @s if entity @s[x=-7,y={y8+6},z=-20,dx=14,dy=3,dz=5] run function gnomon:f8/solo']+every(8,20,f'effect give {P%8} minecraft:resistance 2 4 true'),time=2400)
# ---------------- bosses
BO={4:dict(m='princess_dawn',s=.8,hp=(110,70),dmg=6,spd=.29,cd=80,nm=('Зара, Принцесса Рассвета','Zara, Princess of Dawn'),say=('Зара: «Покажи, стоишь ли ты утра!»','Zara: "Show me you are worth a morning!"'),ab=['circles','dash','shades']),
7:dict(m='princess_dusk',s=.8,hp=(160,90),dmg=7,spd=.31,cd=75,nm=('Веспера, Принцесса Заката','Vespera, Princess of Dusk'),say=('Веспера: «Занавес. Не моргай».','Vespera: "Curtain. Do not blink."'),ab=['wavefx','vanish','circles','dash']),
9:dict(m='princess_noon',s=.85,hp=(200,110),dmg=8,spd=.27,cd=85,nm=('Элиада, Принцесса Полудня','Eliada, Princess of Noon'),say=('Элиада: «В полдень теней нет. Прятаться негде».','Eliada: "At noon there are no shadows. Nowhere to hide."'),ab=['beams','prisms','starfall','wavefx']),
10:dict(m='king',s=1.25,hp=(320,150),dmg=10,spd=.26,cd=85,nm=('Гелиарх, Король-Полдень','Heliarch, the Noon King'),say=('Гелиарх: «Я повесил это небо, чтобы вы не боялись темноты. И вы пришли его сорвать?»','Heliarch: "I hung this sky so you would not fear the dark. And you came to tear it down?"'),ab=['circles','wavefx','shades','dash'],ab2=['beams','prisms','starfall','wavefx'],ab3=['beams','starfall','vanish','prisms','wavefx'])}
for k,b in BO.items():
    y=B(k);s=b['s'];pl=P%k;boss=f'@e[type=zombie,tag=gn.boss{k},limit=1]';name=tr(f'boss{k}',*b['nm'],color='gold');h=round(1.5*s+.12,2)
    fn(f'f{k}/spawn',f"summon zombie ~ ~ ~ {{Tags:[\"gn.e{k}\",\"gn.boss{k}\"],Silent:1b,PersistenceRequired:1b,CanPickUpLoot:0b,DeathLootTable:\"minecraft:empty\",active_effects:[{{id:\"minecraft:invisibility\",amplifier:0b,duration:-1,show_particles:0b}}],{attrs(hp=b['hp'][0],spd=b['spd'],dmg=b['dmg'],fol=64,kb=.8,rein=0,scale=1.15 if k<10 else 1.7)},CustomName:'{name}'}}",
      'summon '+disp(b['m'],[f'gn.e{k}',f'gn.body{k}'],s,'teleport_duration:2',light=False),'summon '+disp('halo',[f'gn.e{k}',f'gn.halo{k}'],round(s*.75,2),'teleport_duration:2'),
      f'scoreboard players set #hp{k} gn.v {b["hp"][0]}',*[f'execute if score #n{k} gn.v matches {i}.. run scoreboard players add #hp{k} gn.v {b["hp"][1]}' for i in range(1,6)][1:],f'scoreboard players operation #mx{k} gn.v = #hp{k} gn.v',f'execute store result storage gnomon:tmp hp int 1 run scoreboard players get #hp{k} gn.v',f'execute as {boss} run function gnomon:lib/sethp with storage gnomon:tmp',f'execute store result bossbar gnomon:f{k} max run scoreboard players get #mx{k} gn.v',f'bossbar set gnomon:f{k} name {name}',
      f'tellraw {ALL%k} '+tr(f'say{k}',*b['say'],color='gold'),'particle minecraft:flash ~ ~1 ~','playsound minecraft:item.trident.thunder hostile @a[distance=..60] ~ ~ ~ 2 1.2',f'scoreboard players set #cd{k} gn.v 60',*[f'scoreboard players set #{v}{k} gn.v 0' for v in('sh','stun','dash')],f'scoreboard players set #ph{k} gn.v 1')
    phases=k==10
    fn(f'f{k}/boss',f'tp @e[type=item_display,tag=gn.body{k},limit=1] ~ ~{h} ~ ~ 0',f'execute rotated ~ 0 run tp @e[type=item_display,tag=gn.halo{k},limit=1] ^ ^{round(s*2.35,2)} ^-0.5 ~ 0',f'execute store result score #hp{k} gn.v run data get entity @s Health','execute if entity @s[nbt={HurtTime:9s}] run function gnomon:lib/hurt',
      f'execute positioned 0.5 {y} 0.5 unless entity @s[distance=..24] run tp @s 0.5 {y} 0.5',f'execute if entity @s[y={y},dy=12] unless entity @s[x=-28,z=-28,dx=56,dz=44] run tp @s 0.5 {y} 0.5',
      f'execute if score #stun{k} gn.v matches 1.. run return run function gnomon:f{k}/stunned',f'execute if score #sh{k} gn.v matches 1 run return run function gnomon:f{k}/shield',f'execute if score #dash{k} gn.v matches 1.. run return run function gnomon:f{k}/dashing',
      *([l for ph,pc in((2,66),(3,33)) for l in(f'scoreboard players operation #lim gn.v = #mx{k} gn.v',f'scoreboard players set #pc gn.v {pc}','scoreboard players operation #lim gn.v *= #pc gn.v','scoreboard players operation #lim gn.v /= #c100 gn.v',f'execute if score #ph{k} gn.v matches {ph-1} if score #hp{k} gn.v <= #lim gn.v run function gnomon:f{k}/phase{ph}')] if phases else []),
      f'scoreboard players remove #cd{k} gn.v 1',f'execute if score #cd{k} gn.v matches ..0 run function gnomon:f{k}/cast')
    if phases:
        for ph,(ru,en) in {2:('Гелиарх: «Смотри вверх! Разве они не прекрасны?»','Heliarch: "Look up! Are they not beautiful?"'),3:('Гелиарх: «Тогда пусть падают все!»','Heliarch: "Then let them all fall!"')}.items(): fn(f'f{k}/phase{ph}',f'scoreboard players set #ph{k} gn.v {ph}',f'tellraw {ALL%k} '+tr(f'phase{ph}',ru,en,color='gold'),'playsound minecraft:entity.ender_dragon.growl hostile @a[distance=..60] ~ ~ ~ 1 1.4',f'function gnomon:f{k}/starfall',f'scoreboard players set #cd{k} gn.v 60')
        fn(f'f{k}/cast',f'scoreboard players set #cd{k} gn.v {b["cd"]}',f'execute if score #ph{k} gn.v matches 3 run scoreboard players set #cd{k} gn.v 65',*[f'execute if score #ph{k} gn.v matches {i} run return run function gnomon:f{k}/cast{i}' for i in(1,2,3)])
        sets=[('cast1',b['ab']),('cast2',b['ab2']),('cast3',b['ab3'])];need=set(b['ab']+b['ab2']+b['ab3'])
    else: sets=[('cast',b['ab'])];need=set(b['ab'])
    for nme,ab in sets: fn(f'f{k}/{nme}',*([f'scoreboard players set #cd{k} gn.v {b["cd"]}'] if nme=='cast' else []),rnd('#a',0,len(ab)-1),*[f'execute if score #a gn.v matches {i} run return run function gnomon:f{k}/{a}' for i,a in enumerate(ab)])
    circ='summon '+disp('decal_target',[f'gn.e{k}','gn.circ','gn.new'],2)
    if 'circles' in need: fn(f'f{k}/circles',f'execute at {pl} positioned ~ {y+.04} ~ run {circ}','tag @e[tag=gn.new] remove gn.new',f'scoreboard players set #volley{k} gn.v 2','playsound minecraft:block.beacon.ambient hostile @a[distance=..60] ~ ~ ~ 2 2')
    if 'starfall' in need: fn(f'f{k}/starfall',*[circ]*10,f'spreadplayers 0.5 0.5 4 15 under {y+3} false @e[tag=gn.new]',f'execute as @e[tag=gn.new] at @s run tp @s ~ {y+.04} ~',f'execute at {pl} positioned ~ {y+.05} ~ run {circ}','execute at @e[tag=gn.new] run particle minecraft:end_rod ~ ~12 ~ 0.1 6 0.1 0 30 force','tag @e[tag=gn.new] remove gn.new','playsound minecraft:entity.firework_rocket.twinkle hostile @a[distance=..60] ~ ~ ~ 2 0.6')
    if 'wavefx' in need: fn(f'f{k}/wavefx',f'execute positioned ~ {y+.06} ~ run summon '+disp('decal_wave',[f'gn.e{k}','gn.wave'],sc=(.1,1,.1)),'playsound minecraft:entity.warden.sonic_charge hostile @a[distance=..60] ~ ~ ~ 1.5 1.6',f'title {pl} actionbar '+tr('jump','Прыгайте!','Jump!',color='gold'))
    if 'beams' in need: fn(f'f{k}/beams',*[f'execute positioned 0.5 {y+1} 0.5 run summon '+disp('sunbeam',[f'gn.e{k}','gn.beam','gn.new',f'gn.r{a}'],sc=(1,1,14),extra='teleport_duration:2') for a in(0,180)],*[f'execute as @e[tag=gn.new,tag=gn.r{a}] at @s run tp @s ~ ~ ~ {a+45} 0' for a in(0,180)],'tag @e[tag=gn.new] remove gn.new','playsound minecraft:block.beacon.activate hostile @a[distance=..60] ~ ~ ~ 2 0.7')
    if 'shades' in need: fn(f'f{k}/shade1','summon '+zombie(k,12,.27,3))
    if 'shades' in need: fn(f'f{k}/shades',f'execute store result score #x gn.v if entity @e[tag=gn.mob{k}]',f'execute if score #x gn.v matches 6.. run return run function gnomon:f{k}/circles',f'function gnomon:f{k}/shade1',*[f'execute if score #n{k} gn.v matches {i}.. run function gnomon:f{k}/shade1' for i in(1,2,3,4)],*scatter(k))
    if 'vanish' in need: fn(f'f{k}/vanish',f'effect give {pl} minecraft:darkness 4 0 true','particle minecraft:witch ~ ~1.2 ~ 0.5 1 0.5 0.1 60','playsound minecraft:entity.illusioner.mirror_move hostile @a[distance=..60] ~ ~ ~ 2 0.7',f'execute at @r[scores={{gn.floor={k},gn.play=1}}] rotated ~ 0 positioned ^ ^ ^-3 if block ~ ~ ~ #gnomon:open if block ~ ~1 ~ #gnomon:open run tp {boss} ~ ~ ~ ~ 0')
    if 'dash' in need: fn(f'f{k}/dash',f'scoreboard players set #dash{k} gn.v 22','data merge entity @s {NoAI:1b}',f'execute facing entity {(pl[:-1])},sort=nearest,limit=1] feet rotated ~ 0 run tp @s ~ ~ ~ ~ 0','particle minecraft:crit ~ ~1 ~ 0.5 0.8 0.5 0.2 40','playsound minecraft:entity.breeze.inhale hostile @a[distance=..60] ~ ~ ~ 2 1')
    fn(f'f{k}/dashing',f'scoreboard players remove #dash{k} gn.v 1',f'execute if score #dash{k} gn.v matches 1..11 rotated ~ 0 if block ^ ^ ^1.2 #gnomon:open if block ^ ^1 ^1.2 #gnomon:open run tp @s ^ ^ ^0.95 ~ 0',f'execute if score #dash{k} gn.v matches 1..11 run particle minecraft:flame ~ ~0.6 ~ 0.3 0.4 0.3 0.02 8',f'execute if score #dash{k} gn.v matches 1..11 as @a[distance=..1.9,scores={{gn.play=1}}] run damage @s {b["dmg"]} minecraft:mob_attack by {boss}',f'execute if score #dash{k} gn.v matches 0 run data merge entity @s {{NoAI:0b}}')
    if 'prisms' in need:
        fn(f'f{k}/prisms',f'scoreboard players set #sh{k} gn.v 1','data merge entity @s {Invulnerable:1b,NoAI:1b}',f'tp @s 0.5 {y} 0.5',*[f'execute positioned {x}.5 {y} {z}.5 run summon interaction ~ ~ ~ {{width:1.4f,height:2.2f,response:1b,Tags:["gn.e{k}","gn.prism{k}"],Passengers:[{{id:"minecraft:item_display",Tags:["gn.e{k}"],{IT("crystal")},Glowing:1b,brightness:{{sky:15,block:15}},transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,-1f,0f],scale:[1.8f,1.8f,1.8f]}}}}]}}' for x,z in((-13,-9),(13,-9),(-13,9),(13,9))],f'title {pl} actionbar '+tr('prism','Щит! Ударьте все четыре кристалла','Shield! Strike all four crystals',color='yellow'),'playsound minecraft:block.beacon.power_select hostile @a[distance=..60] ~ ~ ~ 2 0.8')
        fn(f'f{k}/shield','particle minecraft:end_rod ~ ~1.5 ~ 0.9 1.2 0.9 0.01 4',f'execute as @e[type=interaction,tag=gn.prism{k}] if data entity @s attack at @s run function gnomon:lib/shatter',f'execute if score #m20 gn.v matches 0 if score #hp{k} gn.v < #mx{k} gn.v run function gnomon:f{k}/regen',f'execute if score #m20 gn.v matches 10 at {pl[:-1]},sort=random,limit=1] positioned ~ {y+.04} ~ run {circ}','tag @e[tag=gn.new] remove gn.new',f'execute unless entity @e[type=interaction,tag=gn.prism{k}] run function gnomon:f{k}/unshield')
        fn(f'f{k}/regen',f'scoreboard players add #hp{k} gn.v 3',f'execute if score #hp{k} gn.v > #mx{k} gn.v run scoreboard players operation #hp{k} gn.v = #mx{k} gn.v',f'execute store result entity @s Health float 1 run scoreboard players get #hp{k} gn.v')
        fn(f'f{k}/unshield',f'scoreboard players set #sh{k} gn.v 0',f'scoreboard players set #stun{k} gn.v 100','data merge entity @s {Invulnerable:0b}','playsound minecraft:block.glass.break hostile @a[distance=..60] ~ ~ ~ 2 0.5',f'title {pl} actionbar '+tr('stun','Щит разбит — бейте!','The shield is broken. Strike!',color='green'))
    else: fn(f'f{k}/shield','return 0')
    fn(f'f{k}/stunned',f'scoreboard players remove #stun{k} gn.v 1','particle minecraft:crit ~ ~2.4 ~ 0.4 0.1 0.4 0.1 2',f'execute if score #stun{k} gn.v matches 0 run data merge entity @s {{NoAI:0b}}')
    floor(k,[f'execute positioned 0.5 {y} -8.5 run function gnomon:f{k}/spawn'],[f'execute unless entity @e[type=zombie,tag=gn.boss{k}] run return run function gnomon:f{k}/{"guardian" if k in GUARD else "win"}',f'execute as {boss} at @s run function gnomon:f{k}/boss',f'execute store result bossbar gnomon:f{k} value run scoreboard players get #hp{k} gn.v'])
fn('lib/hurt','particle minecraft:damage_indicator ~ ~1.3 ~ 0.3 0.5 0.3 0.1 5','playsound minecraft:entity.player.hurt hostile @a[distance=..30] ~ ~ ~ 0.8 1.3')
fn('lib/shatter','particle minecraft:end_rod ~ ~1 ~ 0.3 0.6 0.3 0.15 40','playsound minecraft:block.amethyst_cluster.break hostile @a[distance=..60] ~ ~ ~ 2 0.8','execute on passengers run kill @s','kill @s')
del F['lib/count']
# ---------------- json data
def out():
    for n,l in F.items():
        p=f'{D}/function/{n}.mcfunction';os.makedirs(os.path.dirname(p),exist_ok=True);open(p,'w').write('\n'.join(l)+'\n')
    for t in('load','tick'): wj(f'{OUT}/data/minecraft/tags/function/{t}.json',dict(values=['gnomon:'+t]))
    wj(D+'/tags/entity_type/drops.json',dict(values=['minecraft:item','minecraft:experience_orb']))
    wj(D+'/tags/entity_type/immune.json',dict(values=['minecraft:'+x for x in 'player item experience_orb item_display block_display text_display interaction marker armor_stand item_frame glow_item_frame painting villager wandering_trader iron_golem snow_golem wolf cat parrot allay horse donkey mule llama trader_llama camel boat chest_boat minecart chest_minecart hopper_minecart furnace_minecart tnt_minecart leash_knot arrow spectral_arrow trident ender_pearl'.split()]))
    wj(D+'/tags/block/open.json',dict(values=['minecraft:'+x for x in 'air cave_air void_air light short_grass tall_grass fern water pink_tulip orange_tulip allium azure_bluet pink_petals oxeye_daisy cornflower dandelion snow torch wall_torch'.split()]))
    wj(D+'/damage_type/sunfire.json',dict(message_id='gnomon.sunfire',exhaustion=.1,scaling='never',effects='burning'))
    for t in('bypasses_armor','no_knockback'): wj(f'{OUT}/data/minecraft/tags/damage_type/{t}.json',dict(values=['gnomon:sunfire']))
    RU['death.attack.gnomon.sunfire']='%1$s сгорает под ложным солнцем';EN['death.attack.gnomon.sunfire']='%1$s burned beneath a false sun'
    RU['death.attack.gnomon.sunfire.player']=RU['death.attack.gnomon.sunfire'];EN['death.attack.gnomon.sunfire.player']=EN['death.attack.gnomon.sunfire']
    wj(D+'/predicate/star_night.json',dict(condition='minecraft:all_of',terms=[dict(condition='minecraft:time_check',period=24000,value=dict(min=13500,max=22000)),dict(condition='minecraft:location_check',predicate=dict(can_see_sky=True))]))
    wj(D+'/predicate/sneaking.json',dict(condition='minecraft:entity_properties',entity='this',predicate=dict(flags=dict(is_sneaking=True))))
    wj(D+'/dimension_type/tower.json',dict(ultrawarm=False,natural=False,piglin_safe=False,respawn_anchor_works=False,bed_works=True,has_raids=False,has_skylight=True,has_ceiling=False,coordinate_scale=1.0,ambient_light=.34,fixed_time=18000,logical_height=640,effects='minecraft:overworld',infiniburn='#minecraft:infiniburn_overworld',min_y=0,height=640,monster_spawn_light_level=0,monster_spawn_block_light_limit=0))
    wj(D+'/dimension/tower.json',dict(type='gnomon:tower',generator=dict(type='minecraft:flat',settings=dict(biome='gnomon:tower',lakes=False,features=False,layers=[],structure_overrides=[]))))
    wj(D+'/worldgen/biome/tower.json',dict(has_precipitation=False,temperature=.7,downfall=0.0,effects=dict(fog_color=1579050,sky_color=1185590,water_color=4159204,water_fog_color=329011,grass_color=7979098,particle=dict(probability=.0012,options=dict(type='minecraft:end_rod'))),spawners={},spawn_costs={},carvers={},features=[]))
    comp={'minecraft:custom_model_data':CMD['invite'],'minecraft:custom_data':{'gnomon':'invite'},'minecraft:unbreakable':{'show_in_tooltip':False},'minecraft:rarity':'rare','minecraft:custom_name':INV_N,'minecraft:lore':[INV_L]}
    wj(D+'/recipe/invite.json',dict(type='minecraft:crafting_shaped',category='misc',pattern=['GAG','ACA','GAG'],key=dict(G=dict(item='minecraft:gold_nugget'),A=dict(item='minecraft:amethyst_shard'),C=dict(item='minecraft:clock')),result=dict(id='minecraft:carrot_on_a_stick',count=1,components=comp)))
    def adv(n,parent,icon,ru,en,dru,den,frame='task',m=None):
        T=json.loads(tr(f'adv.{n}',ru,en));DD=json.loads(tr(f'adv.{n}.d',dru,den));ic=dict(id='minecraft:'+icon)
        if m: ic['components']={'minecraft:custom_model_data':CMD[m]}
        d=dict(icon=ic,title=T,description=DD,frame=frame,show_toast=True,announce_to_chat=True)
        o=dict(display=d,criteria=dict(done=dict(trigger='minecraft:impossible')))
        if parent:o['parent']='gnomon:'+parent
        else:d['background']='minecraft:textures/block/deepslate_tiles.png'
        wj(f'{D}/advancement/{n}.json',o)
    c='carrot_on_a_stick'
    adv('root',None,c,'Гномон','The Gnomon','Принять приглашение и войти в Башню','Accept the invitation and enter the Tower',m='invite')
    ic={1:('iron_sword',None),2:('ochre_froglight',None),3:('clock',None),4:(c,'blade_dawn'),5:('candle',None),6:(c,'star'),7:(c,'blade_dusk'),8:('light_blue_stained_glass',None),9:(c,'blade_noon'),10:('golden_helmet',None)}
    for k in range(1,11): adv(f'floor{k}','root' if k==1 else f'floor{k-1}',ic[k][0],NAMES[k][0],NAMES[k][1],f'Пройти испытание {k}-го этажа',f'Pass the trial of floor {k}','challenge' if k==10 else 'goal' if k in(4,7,9) else 'task',ic[k][1])
    adv('summit','floor10',c,'Настоящее небо','The True Sky','Подняться на самый верх','Reach the very top','challenge','skyshard');adv('heir','summit',c,'Наследник Солнца','Heir of the Sun','Принять свет Гелиарха','Accept the light of Heliarch','goal','sun_true');adv('free','summit',c,'Гасящий звёзды','Star Snuffer','Погасить ложные звёзды','Put out the false stars','goal','star')
    for _k in ENT: wj(f'{OUT}/assets/gnomon/models/item/{_k}_spawn_egg.json',dict(parent='minecraft:item/template_spawn_egg'))
    for l,t in(('ru_ru',RU),('en_us',EN)): wj(f'{OUT}/assets/gnomon/lang/{l}.json',t)
    wj(OUT+'/pack.mcmeta',dict(pack=dict(description='Gnomon: Tower of False Stars',pack_format=48,supported_formats=[34,48])))
    os.makedirs(OUT+'/META-INF',exist_ok=True)
    open(OUT+'/META-INF/MANIFEST.MF','w').write('Manifest-Version: 1.0\n\n')
    open(OUT+'/META-INF/neoforge.mods.toml','w').write('''modLoader="lowcodefml"
loaderVersion="[1,)"
license="MIT"

[[mods]]
modId="gnomon"
version="1.0.1"
displayName="Gnomon: Tower of False Stars"
logoFile="gnomon_logo.png"
description=\'\'\'
Башня с десятью испытаниями, ложными звёздами, тремя Принцессами Солнца и Королём-Полднем на вершине.
A tower of ten trials, false stars, three Princesses of the Sun and the Noon King at the top.
\'\'\'

[[dependencies.gnomon]]
modId="neoforge"
type="required"
versionRange="[21.1,)"
ordering="NONE"
side="BOTH"

[[dependencies.gnomon]]
modId="minecraft"
type="required"
versionRange="[1.21.1]"
ordering="NONE"
side="BOTH"
''')
out();print(len(F),'functions',sum(map(len,F.values())),'lines')
