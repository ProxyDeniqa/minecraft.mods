"""Рецепты, добыча, теги, переводы."""
import json, os
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),"..","src/main/resources/")
def js(p,o): os.makedirs(os.path.dirname(R+p),exist_ok=True); json.dump(o,open(R+p,"w",encoding="utf-8"),ensure_ascii=False,indent=1)
D="data/newyear/"
def ing(s): return {"tag":s[1:] if ":" in s else "minecraft:"+s[1:]} if s[0]=="#" else {"item":s if ":" in s else "minecraft:"+s}
def shaped(n,pat,key,count=1): js(D+f"recipe/{n}.json",{"type":"minecraft:crafting_shaped","category":"misc","pattern":pat,"key":{k:ing(v) for k,v in key.items()},"result":{"id":"newyear:"+n,"count":count}})
def less(n,items,count=1): js(D+f"recipe/{n}.json",{"type":"minecraft:crafting_shapeless","category":"misc","ingredients":[ing(i) for i in items],"result":{"id":"newyear:"+n,"count":count}})
shaped("santa_hat",[" W","RR","WW"],{"W":"white_wool","R":"red_wool"})
shaped("elf_hat",[" N","GG","RR"],{"N":"gold_nugget","G":"green_wool","R":"red_wool"})
shaped("snow_maiden_hat",["LDL","BBB","WWW"],{"L":"lapis_lazuli","D":"diamond","B":"light_blue_wool","W":"white_wool"})
shaped("deer_antlers",["S S","SRS"],{"S":"stick","R":"red_wool"})
shaped("red_scarf",["RWR","  R"],{"R":"red_wool","W":"white_wool"}); shaped("blue_scarf",["BWB","  B"],{"B":"blue_wool","W":"white_wool"})
shaped("tinsel",["NSN","S S","NSN"],{"N":"gold_nugget","S":"string"})
shaped("gift_sack",["RSR","RCR","RRR"],{"R":"red_wool","S":"string","C":"chest"})
shaped("mittens",["R R","W W"],{"R":"red_wool","W":"white_wool"})
shaped("skates",["L L","I I"],{"L":"leather","I":"iron_ingot"})
shaped("candy_sword",["C","C","G"],{"C":"newyear:candy_block","G":"diamond"})
shaped("blizzard_staff",[" DB"," BD","S  "],{"D":"diamond","B":"blue_ice","S":"blaze_rod"})
less("ice_ball",["snowball","snowball","snowball","snowball","ice"],4)
shaped("sled",["W  ","PPP","III"],{"W":"red_wool","P":"#planks","I":"iron_ingot"})
less("gingerbread",["wheat","wheat","sugar","honey_bottle"],4)
less("candy_cane",["sugar","sugar","red_dye"],3)
shaped("candy_block",["CC","CC"],{"C":"newyear:candy_cane"})
less("cocoa",["milk_bucket","cocoa_beans","sugar","glass_bottle"])
less("mandarin",["apple","orange_dye"])
less("olivier",["bowl","potato","carrot","egg","cooked_porkchop"])
less("gift_wrap",["paper","paper","string","green_dye"],3)
less("sparkler",["stick","gunpowder","iron_nugget"],3)
shaped("christmas_tree",[" S ","LGL","LTL"],{"S":"gold_ingot","L":"spruce_leaves","G":"glowstone_dust","T":"spruce_sapling"})
shaped("garland",["SSS","RGB"],{"S":"string","R":"red_dye","G":"glowstone_dust","B":"blue_dye"},6)
shaped("wreath",["LLL","LRL","LLL"],{"L":"spruce_leaves","R":"red_dye"},2)
shaped("salute",["RRR","PPP","PGP"],{"R":"firework_rocket","P":"paper","G":"gunpowder"},2)
surv=[{"condition":"minecraft:survives_explosion"}]
def self_drop(b,cond=None): js(D+f"loot_table/blocks/{b}.json",{"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"newyear:"+b,**({"conditions":[cond]} if cond else {})}],"conditions":surv}]})
for b in("candy_block","wreath","salute","gift_red","gift_green","gift_blue"): self_drop(b)
self_drop("christmas_tree",{"condition":"minecraft:block_state_property","block":"newyear:christmas_tree","properties":{"half":"lower"}})
js(D+"loot_table/blocks/garland.json",{"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"newyear:garland","functions":[{"function":"minecraft:set_count","add":True,"count":1,"conditions":[{"condition":"minecraft:block_state_property","block":"newyear:garland","properties":{d:"true"}}]} for d in("north","south","east","west","up","down")]+[{"function":"minecraft:set_count","add":True,"count":-1}]}]}]})
def it(n,w,a=1,b=None):
    e={"type":"minecraft:item","name":n if ":" in n else "newyear:"+n,"weight":w}
    if a!=1 or b: e["functions"]=[{"function":"minecraft:set_count","count":{"type":"minecraft:uniform","min":a,"max":b or a}}]
    return e
js(D+"loot_table/gift.json",{"type":"minecraft:gift","pools":[
 {"rolls":{"type":"minecraft:uniform","min":1,"max":2},"entries":[it("mandarin",10,2,5),it("gingerbread",10,2,5),it("candy_cane",10,2,6),it("cocoa",6),it("olivier",5),it("sparkler",8,2,4),it("ice_ball",8,4,12),it("gift_wrap",5,1,3),it("salute",4)]},
 {"rolls":1,"entries":[it("santa_hat",4),it("elf_hat",4),it("deer_antlers",4),it("snow_maiden_hat",2),it("red_scarf",4),it("blue_scarf",4),it("tinsel",4),it("mittens",4),it("skates",3),it("gift_sack",1),it("sled",2),it("candy_sword",1),it("garland",6,4,10),it("wreath",4),
   it("minecraft:emerald",8,2,6),it("minecraft:diamond",5,1,3),it("minecraft:golden_apple",4),it("minecraft:experience_bottle",6,4,10),it("minecraft:iron_ingot",8,4,10),it("minecraft:music_disc_wait",1),it("minecraft:enchanted_golden_apple",1)]}]})
js("data/minecraft/tags/block/mineable/axe.json",{"values":["newyear:christmas_tree","newyear:wreath","newyear:garland"]})
js("data/minecraft/tags/item/swords.json",{"values":["newyear:candy_sword"]})
# имя: (рус, англ, подсказка рус, подсказка англ)
N={"santa_hat":("Шапка Деда Мороза","Santa Hat","Иногда удваивает содержимое подарка","Sometimes doubles what a gift gives"),
"elf_hat":("Колпак эльфа","Elf Hat","Скорость +8%","Speed +8%"),"snow_maiden_hat":("Кокошник Снегурочки","Snow Maiden Kokoshnik","Лечит, пока на тебя падает снег","Heals you under falling snow"),
"deer_antlers":("Оленьи рога","Deer Antlers","Прыжок выше, падение мягче","Higher jump, softer landing"),"red_scarf":("Красный шарф","Red Scarf","Не даёт замёрзнуть","Keeps you from freezing"),
"blue_scarf":("Синий шарф","Blue Scarf","Не даёт замёрзнуть","Keeps you from freezing"),"tinsel":("Мишура","Tinsel","Красиво сверкает. Удача +1","Sparkles nicely. Luck +1"),
"gift_sack":("Мешок с подарками","Gift Sack","27 мест. Открывается в руке или на спине","27 slots. Opens in hand or on your back"),"mittens":("Варежки","Mittens","Обычные снежки наносят урон","Snowballs deal damage"),
"skates":("Коньки","Ice Skates","Скорость +45% на снегу и льду","Speed +45% on snow and ice"),"candy_sword":("Меч-леденец","Candy Cane Sword","Удар замораживает и замедляет","Hits freeze and slow"),
"blizzard_staff":("Посох вьюги","Blizzard Staff","ПКМ: ледяной конус. Shift+ПКМ: взрыв холода вокруг","Use: ice cone. Sneak-use: frost blast around you"),"ice_ball":("Ледяной снежок","Ice Ball","",""),"sled":("Сани","Sled","Летят по снегу и льду, есть место для друга","Fast on snow and ice, seats two"),
"gingerbread":("Пряничный человечек","Gingerbread Man","",""),"candy_cane":("Леденец","Candy Cane","",""),"cocoa":("Какао с зефирками","Cocoa with Marshmallows","Согревает и лечит","Warms and heals"),"mandarin":("Мандарин","Mandarin","",""),"olivier":("Оливье","Olivier Salad","",""),
"gift_wrap":("Подарочная бумага","Gift Wrap","Возьми подарок в левую руку и нажми ПКМ","Hold a present in your offhand and use"),"wrapped_gift":("Подарок от друга","Gift from a Friend","ПКМ, чтобы открыть","Use to open"),"sparkler":("Бенгальский огонь","Sparkler","Держи ПКМ","Hold use"),
"ded_moroz_spawn_egg":("Яйцо призыва Деда Мороза","Ded Moroz Spawn Egg","","")}
BL={"christmas_tree":("Новогодняя ёлка","Christmas Tree"),"garland":("Гирлянда","Garland"),"wreath":("Рождественский венок","Christmas Wreath"),"gift_red":("Красный подарок","Red Gift"),"gift_green":("Зелёный подарок","Green Gift"),"gift_blue":("Синий подарок","Blue Gift"),"salute":("Салют","Firework Battery"),"candy_block":("Леденцовый блок","Candy Block")}
M={"itemGroup.newyear":("Новый год","New Year"),"entity.newyear.ded_moroz":("Дед Мороз","Ded Moroz"),"entity.newyear.sled":("Сани","Sled"),"entity.newyear.ice_ball":("Ледяной снежок","Ice Ball"),
"key.categories.newyear":("Новый год","New Year"),"key.newyear.outfit":("Новогодний наряд","New Year outfit"),"key.newyear.sack":("Открыть мешок на спине","Open worn sack"),"screen.newyear.outfit":("Новогодний наряд","New Year Outfit"),
"slot.newyear.head":("Голова","Head"),"slot.newyear.neck":("Шея","Neck"),"slot.newyear.back":("Спина","Back"),"slot.newyear.hands":("Руки","Hands"),"slot.newyear.feet":("Ноги","Feet"),"tip.newyear.slot":("Наряд: %s","Outfit: %s"),
"msg.newyear.blizzard":("Надвигается метель! Держитесь ближе к дому","A blizzard is coming! Stay close to home"),"msg.newyear.blizzard_end":("Метель утихла","The blizzard has passed"),
"msg.newyear.tree_gift":("Под ёлкой нашёлся подарок!","You found a gift under the tree!"),"msg.newyear.tree_empty":("Сегодня под ёлкой пусто. Загляни завтра","Nothing under the tree today. Come back tomorrow"),
"msg.newyear.moroz_came":("Дед Мороз пришёл к игроку %s! Скорее за подарками","Ded Moroz is visiting %s! Hurry for the gifts"),"msg.newyear.moroz_again":("Хо-хо! Ты свой подарок уже получил","Ho-ho! You already got your gift"),"msg.newyear.moroz_bad":("Дед Мороз: Драться нехорошо! Вот тебе уголёк","Ded Moroz: Fighting is naughty! Here is some coal"),
"msg.newyear.wrap_empty":("Сначала возьми подарок в левую руку","Hold an item in your offhand first"),"msg.newyear.from":("От: %s","From: %s"),"msg.newyear.no_sack":("Мешок не надет","You are not wearing a sack"),
"msg.newyear.minutes":("До Нового года %s мин.!","%s min. until New Year!"),"msg.newyear.bar":("До Нового года %s","New Year in %s"),"msg.newyear.happy":("С Новым годом!","Happy New Year!"),"msg.newyear.happy_sub":("Счастья в %s году","Best wishes for %s"),
"msg.newyear.cmd_winter_on":("Зима включена","Winter is on"),"msg.newyear.cmd_winter_off":("Зима выключена, снег начнёт таять","Winter is off, the snow will melt"),
"subtitles.newyear.wind":("Воет вьюга","Blizzard howls"),"subtitles.newyear.bells":("Звенят бубенцы","Sleigh bells ring"),"subtitles.newyear.jingle":("Играет музыкальная шкатулка","Music box plays")}
say=[("Хо-хо-хо! С наступающим, внучок!","Ho-ho-ho! Happy New Year, my child!"),("Хорошо вёл себя в этом году? Держи подарок!","Were you good this year? Here is a gift!"),("Долго я шёл через метель, чтобы тебя поздравить!","I came through the blizzard to greet you!"),("Мороз и солнце! А крипера ты в этом году обижал?","Were you mean to creepers this year?"),("Расти большой и не копай под себя!","Grow big, and never dig straight down!")]
for i,(a,b) in enumerate(say): M[f"msg.newyear.moroz_say{i}"]=("Дед Мороз: "+a,"Ded Moroz: "+b)
for k,l in((0,"ru_ru"),(1,"en_us")):
    o={f"item.newyear.{n}":v[k] for n,v in N.items()}; o.update({f"item.newyear.{n}.tip":v[k+2] for n,v in N.items() if v[2]}); o.update({f"block.newyear.{n}":v[k] for n,v in BL.items()}); o.update({n:v[k] for n,v in M.items()})
    js(f"assets/newyear/lang/{l}.json",o)
js("newyear.mixins.json",{"required":True,"minVersion":"0.8","package":"com.newyear.mixin","compatibilityLevel":"JAVA_21","mixins":["BiomeMixin"],"injectors":{"defaultRequire":1}})
print("data ok")
