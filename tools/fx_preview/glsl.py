import os;ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import json,re
MOD=os.environ.get('MOD','dragonphone');A=ROOT+f'/{MOD}/src/main/resources/assets/{MOD}/shaders/'
def src(p):
    s=open(A+'core/'+p).read()
    return re.sub(r'#moj_import <'+MOD+':(.+?)>',lambda m:open(A+'include/'+m[1]).read(),s)
def load(ctx):
    P={}
    for n in('fx','beam','molten_crust','molten_glow','smoke','bloom_down','bloom_up','final'):
        j=json.load(open(A+f'core/{n}.json'));v=j['vertex'].split(':')[1];f=j['fragment'].split(':')[1]
        P[n]=ctx.program(vertex_shader=src(v+'.vsh'),fragment_shader=src(f+'.fsh'))
        have={u for u in P[n]};want={u['name'] for u in j['uniforms']}|{s['name'] for s in j['samplers']}|set(j['attributes'])
        if have-want: print(n,'NOT DECLARED IN JSON',have-want)
        if want-have: print(n,'unused',want-have)
    return P
if __name__=='__main__':
    import moderngl; c=moderngl.create_standalone_context(backend='egl');load(c);print('all shaders compile')
