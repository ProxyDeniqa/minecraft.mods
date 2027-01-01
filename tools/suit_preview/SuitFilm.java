import com.proxydeniqa.kairos.SuitTuning;import com.proxydeniqa.kairos.client.*;import com.proxydeniqa.kairos.client.SuitGeometry.Part;import com.proxydeniqa.kairos.client.fx.*;
import java.io.*;import java.nio.*;import java.util.*;
/** Test scene for the suit: the mod's own geometry, motion, rig and effects, without Minecraft. */
public class SuitFilm{
 static final int G=6,X=34;static byte[][][] w=new byte[2*X][20][2*X];
 static boolean solid(int x,int y,int z){if(y<0)return true;x+=X;z+=X;return x>=0&&z>=0&&x<2*X&&z<2*X&&y<20&&w[x][y][z]!=0;}
 static boolean at(double x,double y,double z){return solid((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z));}
 static ByteBuffer b=ByteBuffer.allocate(1<<26).order(ByteOrder.LITTLE_ENDIAN);static int count;static double[] cam=new double[3];
 static double[] P={0,G,0},O={0,G,0},V=new double[3];static float yaw=0,yawO=0,hy=0,hp=0,hyO=0,hpO=0;
 static SuitMotion m=new SuitMotion();static SuitScene fx=new SuitScene();static SuitScene.Swarm sw;static List<SuitScene.Hit> hits=new ArrayList<>();static float stored,storedO;static int charge;
 static double trauma;static StringBuilder log=new StringBuilder();static Random R=new Random(4);
 static double[][] items=new double[3][];static final double[] DIE={2.5,3.0,3.5};static class Mob{double x,z;int dead=-1;double kx,kz;Mob(double x,double z){this.x=x;this.z=z;}}static List<Mob> mobs=new ArrayList<>();
 static float ss(double a,double b,double t){double x=Math.max(0,Math.min(1,(t-a)/(b-a)));return (float)(x*x*(3-2*x));}
 static double lp(double a,double b,double t){return a+(b-a)*t;}
 // seconds
 static final double ON=.3,UP=3.2,GO=5.0,WALL=8.3,PL1=9.3,PL2=9.9,BE=10.8,BEO=14.6,SL=15.3,SH=18.2,REL=21.4,SW=22.6,BACK=29.6,BL=30.2,DA=34.4,NO=36.6,END=42.6;static int NOVA=0;static final double[] CUT={BL+.9,BL+1.5,BL+2.2,BL+3.0};
 static double[] look(float t){double y=Math.toRadians(lp(yawO,yaw,t)+lp(hyO,hy,t)),p=Math.toRadians(lp(hpO,hp,t));return new double[]{-Math.sin(y)*Math.cos(p),-Math.sin(p),Math.cos(y)*Math.cos(p)};}
 static double[] feet(float t){return new double[]{lp(O[0],P[0],t),lp(O[1],P[1],t),lp(O[2],P[2],t)};}
 static SuitRig.Stance stance(float t,float time){float[][] a=SuitMotion.still();a[0][0]=(float)Math.toRadians(lp(hpO,hp,t));a[0][1]=(float)Math.toRadians(lp(hyO,hy,t));m.pose(a,t,time,a[0][1],a[0][0],false);return new SuitRig.Stance(a,m.root(t),(float)lp(yawO,yaw,t),feet(t));}
 static float[] nor={0,1,0};static double[] cast(double[] o,double[] d){double x=o[0],y=o[1],z=o[2];nor=new float[]{0,1,0};for(int i=0;i<1200;i++){double a=x+d[0]*.03,c=y+d[1]*.03,e=z+d[2]*.03;if(at(a,c,e)){nor=Math.floor(a)!=Math.floor(x)?new float[]{(float)-Math.signum(d[0]),0,0}:Math.floor(c)!=Math.floor(y)?new float[]{0,(float)-Math.signum(d[1]),0}:new float[]{0,0,(float)-Math.signum(d[2])};break;}x=a;y=c;z=e;}return new double[]{x,y,z};}
 static boolean once(double t,double at){return t>=at-1e-9&&t<at+.05-1e-9;}
 static void step(int n){double t=n/20.0;O=P.clone();yawO=yaw;hyO=hy;hpO=hp;storedO=stored;trauma=Math.max(0,trauma-.05);hits.forEach(h->h.age++);hits.removeIf(h->h.age>26);
  m.on=t>=ON;m.flying=t>UP&&t<SL+.9&&!(t>SL&&P[1]<=G+.01);m.boost=t>GO&&t<GO+1.9;
  if(once(t,ON))log.append("assemble "+t+"\n");
  if(once(t,ON+SuitTuning.ASSEMBLE_TICKS/20.0)){fx.locked(P);trauma=.35;log.append("lock "+t+"\n");}
  double[] want=P.clone();
  if(t<UP)want=new double[]{0,G,0};
  else if(t<GO){double k=1-Math.exp(-(t-UP)*2.6);want=new double[]{0,G+3.1*k,0};yaw=(float)(-35*ss(UP+.5,GO-.3,t));}
  else if(t<WALL){double k=(t-GO);double r=9.5,a=ss(0,1,k/3.3)*Math.PI*2;double c=Math.cos(a),s=Math.sin(a);want=new double[]{r*s*1.15,G+3.1+2.2*Math.sin(a*.5)*1.0,r*(1-c)*.42-4*Math.sin(a/2)};}
  else if(t<SL)want=new double[]{0,G+1.7+.12*Math.sin(t*2),0};
  if(t>=SL&&t<SL+3){int k=(int)Math.round((t-SL)*20);if(k==0)log.append("dive "+t+"\n");m.slam=P[1]>G+.01||k<3;double v=k<=SuitTuning.SLAM_WINDUP?.75-.07*k:-Math.min(SuitTuning.SLAM_SPEED,.5+(k-SuitTuning.SLAM_WINDUP)*.5);want=P.clone();if(m.slam){want[1]=Math.max(G,P[1]+v);if(want[1]<=G&&k>4){m.slam=false;m.land();fx.ground(new double[]{want[0],G,want[2]},7,1);trauma=1.1;log.append("slam "+t+"\n");for(int i=0;i<70;i++){double a=R.nextDouble()*6.28,q=.4+R.nextDouble()*3.4;fx.clod(want[0]+Math.cos(a)*q,G+.1,want[2]+Math.sin(a)*q,Math.cos(a)*.16,.25+.45*R.nextDouble(),Math.sin(a)*.16,.09f+.09f*R.nextFloat(),i%3==0?new float[]{.25f,.38f,.16f}:new float[]{.34f,.24f,.16f});}}}}
  if(once(t,UP)){m.launch();fx.ground(P,2.6f,.25f);trauma=.5;log.append("launch "+t+"\n");}
  if(once(t,GO)){fx.boom(new double[]{P[0],P[1]+1,P[2]},look(1));trauma=.6;log.append("boost "+t+"\n");}
  P=want;for(int i=0;i<3;i++)V[i]=P[i]-O[i];
  if(t>GO+.02&&t<WALL-.25){yaw=(float)Math.toDegrees(Math.atan2(-V[0],V[2]));while(yaw-yawO>180)yaw-=360;while(yaw-yawO<-180)yaw+=360;}else if(t>=WALL-.25){float to=t<SL?0:t<SH?0:25;yaw=(float)(((yaw%360)+540)%360-180);yawO=yaw+(yawO-yaw)%360;yaw+=(to-yaw)*.25f;}
  double y=Math.toRadians(yaw);double f=-Math.sin(y)*V[0]+Math.cos(y)*V[2],r=-Math.cos(y)*V[0]-Math.sin(y)*V[2];m.forward=(float)f;m.right=(float)r;m.up=(float)V[1];m.turning=yaw-yawO;
  hy=0;hp=t<UP?-4:0;if(t>PL1-.4&&t<PL1+.4){hy=-22;hp=2;}else if(t>=PL1+.4&&t<BE){hy=16;hp=-6;}else if(t>=BE&&t<BEO+.3){hy=(float)lp(18,-26,ss(BE+1,BEO,t));hp=(float)(2-7*Math.sin(ss(BE+1,BEO,t)*Math.PI));}
  if(t>SH-.3&&t<REL+.5){hp=2;}
  m.aim=t>PL1-.35&&t<PL1||t>PL2-.3&&t<PL2||t>BE&&t<BEO;boolean fire=t>=BE+SuitTuning.BEAM_CHARGE/20.0&&t<BEO;charge=t>BE&&!fire&&t<BEO?(int)((t-BE)*20):0;m.fire=fire;
  if(once(t,BE))log.append("charge "+t+"\n");
  for(double q:new double[]{PL1,PL2})if(once(t,q)){SuitRig.Stance s=stance(1,n);double[] o=s.muzzle(m.recoil(1)),h=cast(eye(1),look(1));fx.pulse(o,h,nor,true);m.shot();trauma=.45;log.append("pulse "+t+"\n");}
  if(once(t,BE+SuitTuning.BEAM_CHARGE/20.0)){fx.ignite(stance(1,n).muzzle(0),look(1));trauma=.6;log.append("beam "+t+" "+(BEO-t)+"\n");}
  m.shield=t>SH&&t<REL;if(once(t,SH))log.append("shield_on "+t+"\n");
  for(int i=0;i<7;i++)if(once(t,SH+.9+i*.32)){double[] L=look(1);double a=(R.nextDouble()-.5)*.9,e=(R.nextDouble()-.4)*.7;double[] d={L[0]*Math.cos(a)-L[2]*Math.sin(a),e,L[2]*Math.cos(a)+L[0]*Math.sin(a)};double l=Math.sqrt(d[0]*d[0]+d[1]*d[1]+d[2]*d[2]);for(int k=0;k<3;k++)d[k]/=l;float p=.35f+.1f*i;hits.add(new SuitScene.Hit(d,p));fx.blocked(new double[]{P[0]+d[0]*1.75,P[1]+1.3+d[1]*1.75,P[2]+d[2]*1.75},d,p);m.hit(p);stored=Math.min(1,stored+.17f);trauma=.25;log.append("block "+t+"\n");}
  if(once(t,REL)){fx.release(new double[]{P[0]+look(1)[0]*1.7,P[1]+1.3,P[2]+look(1)[2]*1.7},look(1),stored);trauma=.9;stored=0;log.append("release "+t+"\n");for(Mob q:mobs)if(Math.hypot(q.x-P[0],q.z-P[2])<9){double[] L=look(1);q.kx=L[0]*.12;q.kz=L[2]*.12;}}
  if(once(t,SW)){SuitRig.Stance s=stance(1,n);sw=fx.swarm(s.pack(),s.way(Part.BODY,0,-.3f,1),SuitTuning.SWARM_SQUADS);m.swarm();log.append("swarm "+t+" "+(BACK-t)+"\n");}
  for(Mob q:mobs){q.x+=q.kx;q.z+=q.kz;q.kx*=.8;q.kz*=.8;}
  if(sw!=null){SuitRig.Stance s=stance(1,n);sw.home=s.pack();sw.bright=.62f;sw.returning=t>BACK-1.0;
   for(int k=0;k<5;k++){SuitScene.Squad q=sw.squads[k];double go=SW+1.1+.1*k,die=SW+DIE[k%3];int mi=k%3;Mob g=mobs.get(mi);double[] it=k<3?items[k]:null;q.idle=q.biting=q.carrying=false;
    if(t<go){q.idle=true;}
    else if(g.dead<0){q.focus=new double[]{g.x,G+1,g.z};q.wide=.95f;q.high=1;q.biting=t>go+.45;if(once(t,die)){g.dead=1;fx.scatter(new double[]{g.x,G+1,g.z});log.append("lock "+t+"\n");items[mi]=new double[]{g.x,G+.3,g.z,g.x,G+.3,g.z};}}
    else if(it!=null&&it[0]<900&&t<BACK-1){double h=t-die;for(int e=0;e<3;e++)it[e+3]=it[e];if(h>.55){if(once(h,.6)||h<.65&&h>=.6)fx.grabbed(it);double dx=P[0]-it[0],dy=P[1]+.9-it[1],dz=P[2]-it[2],l=Math.sqrt(dx*dx+dy*dy+dz*dz);if(l<1.3){fx.grabbed(it);it[0]=it[3]=999;log.append("lock "+t+"\n");q.idle=true;}else{double v=.55/l;it[0]+=dx*v;it[1]+=dy*v;it[2]+=dz*v;q.carrying=true;}}q.focus=new double[]{it[0],it[1],it[2]};q.wide=.5f;q.high=.35f;}
    else q.idle=true;
    if(q.idle){q.focus=new double[]{P[0],P[1]+1.1,P[2]};q.wide=1.7f;q.high=.95f;}}}
  if(once(t,BL)){m.blade=true;log.append("blade_on "+t+"\n");mobs.clear();mobs.add(new Mob(-1.6,10.5));mobs.add(new Mob(1.8,11.5));mobs.add(new Mob(.2,8.5));}
  if(t>BL-.4)yaw+=(((t>DA+.3&&t<NO?-70:0)-yaw)*.3f);
  for(int i=0;i<4;i++){if(once(t,CUT[i])){int kd=i==2?2:i%2;m.slash(kd);trauma=kd==2?.6:.3;double[] e=eyeAt(1,0,-.35,.7),L=look(1);double far=0;double[] h=cast(e,L);far=Math.min(24,Math.sqrt(Math.pow(h[0]-e[0],2)+Math.pow(h[1]-e[1],2)+Math.pow(h[2]-e[2],2)));fx.slash(e,L,kd,SuitTuning.BLADE_SPEED,far,(float)(kd==2?SuitTuning.BLADE_WIDE_THIRD:SuitTuning.BLADE_WIDE));log.append((kd==2?"slash_big ":"slash ")+t+"\n");}
   if(once(t,CUT[i]+.3)&&i>0)for(Mob q:mobs)if(q.dead<0&&(i==2||q==mobs.get(2))){q.dead=1;fx.cut(new double[]{q.x,G+1,q.z},look(1));}}
  for(int i=0;i<2;i++){double w0=DA+i*.9;if(once(t,w0)){m.dash(i==0?1:-1,0);fx.dash(new double[]{P[0],P[1]+1,P[2]},new double[]{i==0?-1:1,0,0});trauma=.3;log.append("dash "+t+"\n");}if(t>=w0&&t<w0+.25){O=P.clone();fx.ghost(P,shot(n),i==1);double yy=Math.toRadians(yaw);double sg=i==0?1.35:-1.35;P=new double[]{P[0]-Math.cos(yy)*sg,P[1],P[2]-Math.sin(yy)*sg};}}
  if(t>=NO&&t<NO+3.1){int k=(int)Math.round((t-NO)*20)+1;m.nova=k;m.blade=false;m.flying=true;if(k==1){mobs.clear();for(int i=0;i<7;i++)mobs.add(new Mob(P[0]+7*Math.cos(i*.9),P[2]+7*Math.sin(i*.9)));log.append("nova_charge "+t+"\n");}O=P.clone();if(k<=SuitTuning.NOVA_RISE)P=new double[]{P[0],P[1]+.32*Math.sin(Math.PI*Math.min(1,(k+2)/20.0)),P[2]};NOVA=Math.max(0,k-SuitTuning.NOVA_RISE);trauma=Math.max(trauma,.25*NOVA/44.0);if(NOVA>0)for(Mob q:mobs){double dx=P[0]-q.x,dz=P[2]-q.z,l=Math.hypot(dx,dz);if(l>2.5){q.x+=dx/l*.07;q.z+=dz/l*.07;}}}
  if(once(t,NO+3.1)){m.nova=0;NOVA=0;fx.supernova(new double[]{P[0],P[1]+3.1,P[2]},15,G);trauma=1.5;mobs.forEach(q->q.dead=1);log.append("nova "+t+"\n");for(int i=0;i<110;i++){double a=R.nextDouble()*6.28,q=.5+R.nextDouble()*6;fx.clod(P[0]+Math.cos(a)*q,G+.1,P[2]+Math.sin(a)*q,Math.cos(a)*.3,.25+.5*R.nextDouble(),Math.sin(a)*.3,.1f+.1f*R.nextFloat(),i%3==0?new float[]{.25f,.38f,.16f}:new float[]{.34f,.24f,.16f});}}
  if(t>NO+3.1)m.flying=true;
  m.tick();frame(1,n);List<SuitScene.Jet> js=new ArrayList<>(fx.jets);int id=0;for(SuitScene.Jet j:js){if(j.power>.05){double fl=Double.NaN;for(int k=0;k<5;k++)if(at(j.at[0],j.at[1]-k-.01,j.at[2])){fl=Math.floor(j.at[1]-k-.01)+1;break;}fx.exhaust(j,fl);if(m.boost&&id<4&&id>1)fx.trail(id,j.at);}id++;}
  if(m.fire&&!fx.beams.isEmpty()&&fx.beams.get(0).hit)fx.scorch(fx.beams.get(0).to,fx.beams.get(0).normal,.34f+.3f*m.power(1),.9f);
  fx.tick(SuitFilm::at);}
 /** EYES=1: the first-person view of the same scene. */
 static final boolean EYES=System.getenv("EYES")!=null;static double[] eyeAt(float t,double a,double u,double f){double[] L=look(t),e=eye(t);double l=Math.hypot(L[0],L[2]);double[] s={-L[2]/l,0,L[0]/l},p={s[1]*L[2]-s[2]*L[1],s[2]*L[0]-s[0]*L[2],s[0]*L[1]-s[1]*L[0]};for(int i=0;i<3;i++)e[i]+=L[i]*f+s[i]*a+p[i]*u;return e;}
 static float[] shot(float time){SuitGeometry.Look k=new SuitGeometry.Look();k.time=time;k.blade=m.blade(1);return SuitRig.shell(stance(1,time),k);}
 static boolean bitten(Mob q){for(SuitScene.Squad k:sw.squads)if(k.biting&&Math.hypot(k.focus[0]-q.x,k.focus[2]-q.z)<1)return true;return false;}
 static double[] eye(float t){double[] f=feet(t);f[1]+=1.62;return f;}
 static void frame(float t,float time){SuitRig.Stance s=stance(t,time);fx.jets.clear();fx.beams.clear();fx.shields.clear();fx.weaves.clear();fx.novas.clear();if(NOVA>0){SuitScene.Nova q=new SuitScene.Nova();double[] f=feet(t);q.core=new double[]{f[0],f[1]+3.1,f[2]};q.charge=(float)Math.min(1,(NOVA-1+t)/SuitTuning.NOVA_CHARGE);fx.novas.add(q);}SuitRig.jets(m,s,V,t,fx.jets);float p=m.progress(t);if(p>0&&p<1){SuitScene.Weave q=new SuitScene.Weave();q.feet=feet(t);q.progress=p;fx.weaves.add(q);}
  float fade=m.beamFade(t);if(charge>0||fade>0){SuitScene.Beam q=new SuitScene.Beam();q.from=EYES?eyeAt(t,.36,-.27,.85-.12*m.recoil(t)):s.muzzle(m.recoil(t));q.to=cast(eye(t),look(t));q.normal=nor.clone();q.hit=true;q.own=EYES;if(charge>0)q.charge=Math.min(1,(charge+t)/SuitTuning.BEAM_CHARGE);q.power=m.beamPower(t);q.fade=charge>0?0:fade;fx.beams.add(q);}
  if(m.shield(t)>0){SuitScene.Shield q=new SuitScene.Shield();q.center=feet(t);q.center[1]+=1.3;q.look=look(t);q.ring=s.ring();if(EYES){q.own=true;q.center[1]+=.15;q.ring=eyeAt(t,-.42,-.34,.6);}q.open=m.shield(t);q.stored=(float)lp(storedO,stored,t);q.hits=hits;fx.shields.add(q);}}
 static float[] rel(double x,double y,double z){return new float[]{(float)(x-cam[0]),(float)(y-cam[1]),(float)(z-cam[2])};}
 static void put(float[] p,float[] uv,int tex,float r,float g,float bl){for(float f:p)b.putFloat(f);for(float f:uv)b.putFloat(f);b.putFloat(tex).putFloat(r).putFloat(g).putFloat(bl);count++;}
 static final float[] UV={0,0,1,0,1,1,0,1};static final int[][] S={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};static final float N=.62f;
 static float li(double x,double y,double z){return y>.5?1f:y<-.5?.5f:Math.abs(z)>Math.abs(x)?.8f:.62f;}
 static void box(double x,double y,double z,double a,double h,double c,float r,float g,float bl){for(int[] n:S){float[] p=new float[12];for(int i=0;i<4;i++){int u=i==1||i==2?1:-1,v=i>=2?1:-1;double[] q=n[0]!=0?new double[]{n[0],u,v}:n[1]!=0?new double[]{u,n[1],v}:new double[]{u,v,n[2]};System.arraycopy(rel(x+q[0]*a/2,y+q[1]*h/2,z+q[2]*c/2),0,p,i*3,3);}float l=li(n[0],n[1],n[2])*N*1.3f;put(p,UV,1,r*l,g*l,bl*l);}}
 static void draw(int f,OutputStream o,float t,double sec)throws IOException{b.clear();count=0;double[][] v=EYES?new double[][]{eye(t),eyeAt(t,0,0,5),{70}}:camera(sec,t);cam=v[0];double tr=Math.max(0,trauma-.05*t);tr*=tr;cam[0]+=tr*.12*Math.sin(sec*62);cam[1]+=tr*.12*Math.sin(sec*78+1);
  double[] d={v[1][0]-cam[0],v[1][1]-cam[1]+tr*.12*Math.sin(sec*54),v[1][2]-cam[2]};double l=Math.sqrt(d[0]*d[0]+d[1]*d[1]+d[2]*d[2]);for(int i=0;i<3;i++)d[i]/=l;double[] r={-d[2],0,d[0]};l=Math.hypot(r[0],r[2]);r[0]/=l;r[2]/=l;double[] u={r[1]*d[2]-r[2]*d[1],r[2]*d[0]-r[0]*d[2],r[0]*d[1]-r[1]*d[0]};float time=(float)(sec*20);b.position(4*256);
  for(int x=-X;x<X;x++)for(int y=3;y<20;y++)for(int z=-X;z<X;z++){int k=w[x+X][y][z+X];if(k==0)continue;for(int[] n:S)if(!solid(x+n[0],y+n[1],z+n[2])){float[] p=new float[12];for(int i=0;i<4;i++){float a=i==1||i==2?1:0,q=i>=2?1:0;System.arraycopy(rel(x+(n[0]!=0?(n[0]>0?1:0):a),y+(n[1]!=0?(n[1]>0?1:0):1-q),z+(n[2]!=0?(n[2]>0?1:0):n[0]!=0?a:q)),0,p,i*3,3);}float e=li(n[0],n[1],n[2])*N;put(p,UV,k==1?1:k==2?2:n[1]>0?3:n[1]<0?2:4,e,e,e);}}
  frame(t,time);SuitRig.Stance s=stance(t,time);SuitGeometry.Look k=new SuitGeometry.Look();k.progress=m.progress(t);k.time=time;k.open=m.open(t);k.cannon=m.cannon(t);k.recoil=m.recoil(t);k.ring=m.shield(t);k.blade=m.blade(t);k.spin=m.spin(t);
  float[][] skin={{0,-4,0,8,8,8},{0,6,0,8,12,4},{-1,4,0,4,12,4},{1,4,0,4,12,4},{0,6,0,4,12,4},{0,6,0,4,12,4}};
  if(!EYES)for(Part q:Part.values()){boolean leg=q.ordinal()>3;float[] z=skin[q.ordinal()];if(k.progress<1)for(int[] n:S){float[] p=new float[12];for(int i=0;i<4;i++){int uu=i==1||i==2?1:-1,vv=i>=2?1:-1;double[] c=n[0]!=0?new double[]{n[0],uu,vv}:n[1]!=0?new double[]{uu,n[1],vv}:new double[]{uu,vv,n[2]};double[] e=s.at(q,(float)(z[0]+c[0]*z[3]/2),(float)(z[1]+c[1]*z[4]/2),(float)(z[2]+c[2]*z[5]/2));System.arraycopy(rel(e[0],e[1],e[2]),0,p,i*3,3);}float e=li(n[0],-n[1],n[2])*N;float[] c=q==Part.HEAD?new float[]{1.35f,1.0f,.85f}:leg?new float[]{.3f,.32f,.55f}:new float[]{.75f,.35f,.5f};put(p,UV,1,c[0]*e,c[1]*e,c[2]*e);}
   SuitGeometry.build(q,q==Part.HEAD?.6f:leg?.28f:q==Part.BODY?.38f:.3f,k,(x,uv,nx,ny,nz,sh,gl)->{float[] p=new float[12];for(int i=0;i<4;i++){double[] e=s.at(q,x[i*3],x[i*3+1],x[i*3+2]);System.arraycopy(rel(e[0],e[1],e[2]),0,p,i*3,3);}double[] n=s.way(q,nx,ny,nz);float e=.5f+.3f*(float)Math.max(0,n[1])+.25f*(float)Math.abs(n[0]*.35+n[2]*.65)+.1f*(float)n[1];e=Math.min(1,e+.12f);e=sh*(gl+(1-gl)*e*.82f);put(p,uv.clone(),0,e,e,e);});}
  for(Mob q:mobs)if(q.dead<0){double j=sw!=null&&bitten(q)?.06*Math.sin(sec*70):0;double x=q.x+j,z=q.z;box(x-.12,G+.37,z,.23,.75,.25,.35f,.35f,.75f);box(x+.13,G+.37,z,.23,.75,.25,.35f,.35f,.75f);box(x,G+1.12,z,.5,.75,.27,.25f,1f,1f);box(x,G+1.75,z,.5,.5,.5,.5f,1f,.45f);box(x-.37,G+1.3,z-.25,.22,.22,.7,.5f,1f,.45f);box(x+.37,G+1.3,z-.25,.22,.22,.7,.5f,1f,.45f);}
  float[][] TI={{1.5f,1.2f,.25f},{.3f,1.3f,1.5f},{1.4f,.35f,.4f}};for(int q=0;q<3;q++){double[] e=items[q];if(e==null||e[0]>900)continue;for(int a=0;a<4;a++){double an=a*1.7+time*.1,ra=.16;box(lp(e[3],e[0],t)+Math.cos(an)*ra,lp(e[4],e[1],t)+.05*a,lp(e[5],e[2],t)+Math.sin(an)*ra,.2,.2,.2,TI[(q+a)%3][0],TI[(q+a)%3][1],TI[(q+a)%3][2]);}}
  SuitScene.Beam q=fx.build(cam,time,t);FxMesh[] M={fx.bricks,fx.marks,fx.puffs,fx.ribbons,fx.balls,fx.streaks,fx.cells,fx.shades,fx.arcsOfLight,fx.shells};for(FxMesh e:M)for(int i=0;i<e.size;i++)b.putFloat(e.data[i]);
  for(SuitScene.Jet j:fx.jets){for(float e:rel(j.at[0],j.at[1],j.at[2]))b.putFloat(e);for(double e:j.dir)b.putFloat((float)e);for(double e:j.drag)b.putFloat((float)e);b.putFloat(j.length).putFloat(j.radius).putFloat(j.power).putFloat(j.seed);}
  int end=b.position();b.position(0);b.putFloat(count);for(FxMesh e:M)b.putFloat(e.vertices());b.putFloat(fx.jets.size());
  double F=1/Math.tan(Math.toRadians(v[2][0])/2),A=16/9.0,nz=.05,fz=300;double[][] w={{r[0]*F/A,r[1]*F/A,r[2]*F/A,0},{u[0]*F,u[1]*F,u[2]*F,0},{d[0]*(fz+nz)/(fz-nz),d[1]*(fz+nz)/(fz-nz),d[2]*(fz+nz)/(fz-nz),-2*fz*nz/(fz-nz)},{d[0],d[1],d[2],0}};for(int c=0;c<4;c++)for(int e=0;e<4;e++)b.putFloat((float)w[e][c]);
  b.putFloat(time);for(double e:cam)b.putFloat((float)(((e%128)+128)%128));boolean live=q!=null&&q.charge<=0&&q.fade>0;for(float e:q==null?new float[3]:rel(q.from[0],q.from[1],q.from[2]))b.putFloat(e);for(float e:q==null?new float[3]:rel(q.to[0],q.to[1],q.to[2]))b.putFloat(e);
  b.putFloat(live?q.width()*(.5f+.5f*q.fade):0).putFloat(q==null?0:q.power).putFloat(live?q.fade:0).putFloat(fx.beamLight).putFloat(fx.dark).putFloat(fx.warp);for(float[] e:new float[][]{fx.lights,fx.lightColors,fx.shocks,fx.shockInfo,fx.smokeLight,fx.smokeColor})for(float g:e)b.putFloat(g);
  o.write(b.array(),0,end);}
 static double[] AN={0,0,0};static double[][] camera(double t,float p){if(t<NO)AN=P.clone();double[] f=feet(p);double[] c,a;double v=50;
  if(t<UP){double k=t/UP,y=-.75+1.0*k;c=new double[]{Math.sin(y)*3.9,G+1.35+.3*k,Math.cos(y)*3.9};a=new double[]{0,G+1.05,0};}
  else if(t<GO){double k=(t-UP)/(GO-UP);c=new double[]{-2.9+.5*k,G+.9+1.0*k,3.6-.3*k};a=new double[]{f[0],lp(G+1.1,f[1]+.75,ss(0,.5,k)),f[2]};v=58;}
  else if(t<WALL){double k=ss(GO,GO+.5,t);double y=Math.toRadians(lp(yawO,yaw,p)+(-150));double[] q={f[0]-Math.sin(y)*-4.2*1.0,f[1]+1.7,f[2]+Math.cos(y)*-4.2};c=new double[]{f[0]+Math.sin(Math.toRadians(yaw)+.75)*4.0,f[1]+1.5,f[2]-Math.cos(Math.toRadians(yaw)+.75)*4.0};a=new double[]{f[0],f[1]+.8,f[2]};v=62;}
  else if(t<BE-.1){c=new double[]{-2.9,f[1]+1.75,-2.6};a=new double[]{.5,f[1]+1.0,3.2};v=62;}
  else if(t<BE+1.2){c=new double[]{-2.1,f[1]+1.5,2.6};a=new double[]{-.3,f[1]+1.15,.2};v=52;}
  else if(t<SL){double k=ss(BE+1.2,SL,t);c=new double[]{3.7-.6*k,f[1]+2.3,-4.2};a=new double[]{-.4,f[1]+1.1,5};v=66;}
  else if(t<SH-.3){double k=ss(SL,SL+.8,t);c=new double[]{4.4,G+1.1+1.2*ss(SL+.9,SH,t),6.2-1.0*ss(SL+.9,SH,t)};a=new double[]{0,Math.max(G+.9,lp(f[1]+1,G+1,.25)),0};v=62;}
  else if(t<REL-.15){double k=ss(SH,REL,t);c=new double[]{-3.6+1.1*k,G+1.8,3.0+.8*k};a=new double[]{-.3,G+1.1,.5};v=54;}
  else if(t<SW-.2){c=new double[]{3.3,G+2.4,-3.6};a=new double[]{-1,G+1.1,4};v=66;}
  else if(t<SW+1.2){double k=ss(SW,SW+1.2,t);c=new double[]{2.6,G+2.0+.3*k,-3.9};a=new double[]{0,G+1.5,0};v=58;}
  else if(t<BACK+.2){double k=ss(SW+1.2,SW+4.4,t);c=new double[]{5.0-.6*k,G+2.9,-2.6-.6*k};a=new double[]{-.2,G+.8,5.2-2.4*k};v=62;}
  else if(t<BL){c=new double[]{2.6,G+2.0,-3.9};a=new double[]{0,G+1.4,0};v=58;}
  else if(t<BL+.8){c=new double[]{-2.4,G+1.5,2.6};a=new double[]{-.2,G+1.0,.3};v=52;}
  else if(t<DA){c=new double[]{-3.4,G+2.4,-3.0};a=new double[]{.6,G+1.1,4.4};v=62;}
  else if(t<NO){c=new double[]{-2.5,G+2.3,-7.2};a=new double[]{-2.0,G+1.0,0};v=66;}
  else{double k=ss(NO,NO+1,t);double[] g={AN[0],G,AN[2]};c=new double[]{g[0]+7.5+4*ss(NO+3,NO+3.5,t),G+2.4+1.5*k,g[2]-10-5*ss(NO+3,NO+3.5,t)};a=new double[]{g[0],G+1.4+2.4*k,g[2]};v=64;}
  return new double[][]{c,a,{v}};}
 public static void main(String[] z)throws Exception{int fps=30;for(int x=-X;x<X;x++)for(int q=-X;q<X;q++){int h=G;double r=Math.hypot(x,q);if(r>22)h+=(int)Math.min(9,(r-22)*.7+1.3*Math.sin(x*.4)+1.3*Math.sin(q*.33+1));if(q>=14&&q<17&&x>-12&&x<11)h=Math.max(h,G+7+(int)(1.4*Math.sin(x*.9)));for(int y=0;y<Math.min(20,Math.max(1,h));y++)w[x+X][y][q+X]=(byte)(q>=14&&q<17&&x>-12&&x<11&&y>=G?1:y==h-1?3:y>h-4?2:1);}
  mobs.add(new Mob(-3.6,5.6));mobs.add(new Mob(.6,7.6));mobs.add(new Mob(4.4,6.0));Set<Integer> only=null;if(z.length>0&&!z[0].isEmpty()){only=new HashSet<>();for(String q:z[0].split(","))only.add((int)Math.round(Double.parseDouble(q)*fps));}
  OutputStream o=new BufferedOutputStream(System.out,1<<20);int done=0;step(0);for(int f=0;f<END*fps;f++){double t=f/(double)fps;int n=(int)Math.floor(t*20+1e-6);while(done<n+1){done++;step(done);}if(only==null||only.contains(f))draw(f,o,(float)(t*20-n),t);}o.flush();try(FileWriter q=new FileWriter("/tmp/suit_log.txt")){q.write(log.toString());}}
}
