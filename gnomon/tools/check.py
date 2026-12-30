import re,os,json,glob
from mecha import Mecha
from beet import Function
from funcs import F,CMD,RU,EN
mc=Mecha(version='1.21');bad=0
for n,l in F.items():
    for i,x in enumerate(l):
        if x.startswith('$'): x=re.sub(r'\$\((sd|dim)\)','minecraft:overworld',x[1:]);x=re.sub(r'\$\(\w+\)','5',x)
        try: mc.parse(Function([x]))
        except Exception as e:
            bad+=1
            if bad<25: print(n,i,str(e)[:300].replace('\n',' '),'\n   ',x[:260])
refs=set();
for n,l in F.items():
    for x in l: refs|={r for r in re.findall(r'function gnomon:([\w/]+)',x)}
print('bad',bad,'missing',refs-set(F),'unused',set(F)-refs-{'load','tick'})
print('lang',set(RU)==set(EN),'no spawner tr',[k for k in re.findall(r'"translate": ?"(gnomon[\w.]+)"',' '.join(sum(F.values(),[]))) if k not in RU])
