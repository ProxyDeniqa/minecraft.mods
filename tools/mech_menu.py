import sys,subprocess;sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import view_mech as V;from PIL import Image
R=V.R
def menu(w,h,k,out,new,old,cols,lv=1,mouse=None,show=None):
    q=V.quads(dict(parts=new,armor=cols[0],trim=cols[1],neon=cols[2],lv=show or lv,pose=dict(tailRise=12,tailCurl=-50)))
    # тот же масштаб, что в HangarScreen
    side=max(104,min(150,w*27//100));L,Rr,T,B=side+6,w-side-6,26,h-62;sc=min((B-T)/72,(Rr-L)/52)*k
    W,H=(Rr-L)*k,int((B-T)*k);M,Rm=V.ortho(dict(yaw=180+28,pitch=8,zoom=sc,cy=0),W,H);M[1,3]=-0.8
    a,_=V.draw(q,M,Rm,W,H);a.save('/tmp/robot.png')
    p=lambda t:str(sum(v<<4*i for i,v in enumerate(t)))+':'+str(V.levels(lv))
    subprocess.run(['javac','-nowarn','-cp',V.C,'-d',V.C,V.J+'BuildCode.java',V.J+'Price.java',V.J+'Upgrade.java',V.J+'Skill.java',V.J+'client/ForgeLayout.java',V.T+'/view/MenuShot.java'],stderr=subprocess.DEVNULL,check=True)
    print(subprocess.run(['java','-Djava.awt.headless=true','-cp',V.C,'com.proxydeniqa.mechforge.client.MenuShot',str(w),str(h),str(k),R+'/mechforge/src/main/resources/assets/mechforge/lang/ru_ru.json',out,'/tmp/robot.png',p(new),p(old),*cols,*map(str,mouse or ())],capture_output=True,text=True))
if __name__=='__main__' and len(sys.argv)<2:
    V.compile();C=('7B3FD6','2B2E38','FF4FD8');menu(480,270,3,'/tmp/m1.png',(0,2,1,0,2,1,2),(1,1,0,0),C);menu(320,240,3,'/tmp/m2.png',(1,2,0,2,1,2,1),(1,1,0,0,1,0,0),C)
