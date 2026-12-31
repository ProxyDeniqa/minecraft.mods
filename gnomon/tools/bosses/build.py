import json, os, sys
from models2 import ALL, effects
A = os.path.abspath(os.path.join(os.path.dirname(__file__), '../../src/main/resources/assets/gnomon'))
def every(): return [f() for f in ALL.values()]+effects()
if __name__ == '__main__':
    os.makedirs(A+'/mesh', exist_ok=True); os.makedirs(A+'/textures/mesh', exist_ok=True)
    for m in every():
        m.bake(); json.dump(m.data(), open(f'{A}/mesh/{m.name}.json', 'w'), separators=(',', ':')); m.tex.save(f'{A}/textures/mesh/{m.name}.png', optimize=True)
        if m.glow: m.glow.save(f'{A}/textures/mesh/{m.name}_glow.png', optimize=True)
        print(m.name, len(m.quads), 'quads', m.size, os.path.getsize(f'{A}/mesh/{m.name}.json')//1024, 'KB', list(m.anims))
