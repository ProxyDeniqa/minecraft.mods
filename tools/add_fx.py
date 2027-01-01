#!/usr/bin/env python3
"""python3 tools/add_fx.py seraphwings|kairossuit
Copies the shader FX engine from dragonphone into another mod as package <mod>.client.fx + shaders. Then call FxHost.start(modBus)."""
import sys,os,shutil,glob,re
R=os.path.dirname(os.path.dirname(os.path.abspath(__file__)));mod=sys.argv[1]
main=[f for f in glob.glob(f'{R}/{mod}/src/main/java/**/*.java',recursive=True) if re.search(r'String MODID = ',open(f).read())][0]
pkg=re.search(r'package ([\w.]+);',open(main).read())[1];cls=os.path.basename(main)[:-5]
S=f'{R}/dragonphone/src/main/java/com/proxydeniqa/dragonphone/';D=os.path.dirname(main)+'/client/fx/';os.makedirs(D,exist_ok=True)
for f in('client/Geo.java','client/FxMesh.java','client/FxScene.java','client/Chips.java','client/PlasmaPipeline.java','Melt.java'):
    s=open(S+f).read()
    s=re.sub(r'package com\.proxydeniqa\.dragonphone(\.client)?;',f'package {pkg}.client.fx;',s)
    s=s.replace('import com.proxydeniqa.dragonphone.Melt;\n','').replace('import com.proxydeniqa.dragonphone.DragonPhoneMod;',f'import {pkg}.{cls};').replace('DragonPhoneMod','%s'%cls)
    s=s.replace('com.proxydeniqa.dragonphone.client',f'{pkg}.client.fx').replace('Dragon Phone:',mod+':')
    open(D+os.path.basename(f),'w').write(s)
open(D+'FxHost.java','w').write(open(R+'/tools/fx_kit/FxHost.java.txt').read().replace('@PKG@',pkg))
A=f'{R}/{mod}/src/main/resources/assets/{mod}/shaders';shutil.copytree(f'{R}/dragonphone/src/main/resources/assets/dragonphone/shaders',A,dirs_exist_ok=True)
for f in glob.glob(A+'/**/*',recursive=True):
    if os.path.isfile(f): s=open(f).read();open(f,'w').write(s.replace('dragonphone:',mod+':'))
print('FX engine added to',mod,'| now call FxHost.start(modBus) in the client class')
