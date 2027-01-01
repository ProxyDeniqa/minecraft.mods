import com.proxydeniqa.dragonphone.*;
import com.proxydeniqa.dragonphone.client.*;
import java.util.*;
/** Second preview film: sleep, wake, walk, shock field, meteor. Runs the mod's own motion, geometry and effects. */
public class Show extends Film implements Film.Stage{
 static final int G=14;static Random Q=new Random(8);
 // seconds
 static final double WAKE=2.6,STRETCH=4.3,WALK=7.6,STOP=12.2,EMP=12.9,EMPEND=EMP+(DragonTuning.EMP_CHARGE+DragonTuning.EMP_FIELD)/20.0,DIVE=EMPEND+.7,FALLH=66;
 static double LASTROAR=99;static double HIT=DIVE+1.35;
 static class Mob{double x,y,z,xo,yo,zo,home;boolean held,dead;}static List<Mob> mobs=new ArrayList<>();
 static void setup(){END=DIVE+7.2;X0=-46;X1=46;Z0=-46;Z1=46;Y1=G+7;FLOOR=G;STAGE=new Show();w=new byte[X1-X0][Y1][Z1-Z0];heat=new float[X1-X0][Y1][Z1-Z0];heatO=new float[X1-X0][Y1][Z1-Z0];
  for(int x=X0;x<X1;x++)for(int z=Z0;z<Z1;z++){int h=G;double r=Math.hypot(x,z+6);if(r>24)h+=(int)Math.max(0,(r-24)*.12+1.2*Math.sin(x*.3)+1.1*Math.sin(z*.27+1));h=Math.min(h,Y1-1);for(int y=0;y<h;y++)w[x-X0][y][z-Z0]=(byte)(y==h-1?3:y>h-4?2:1);}
  int[][] t={{25,13},{-27,-20},{23,-22}};for(int[] p:t){int gy=0;while(solid(p[0],gy,p[1]))gy++;for(int y=0;y<5&&gy+y<Y1;y++)w[p[0]-X0][gy+y][p[1]-Z0]=(byte)(y<3?2:3);for(int i=-1;i<2;i++)for(int j=-1;j<2;j++)if(gy+3<Y1)w[p[0]+i-X0][gy+3][p[1]+j-Z0]=3;}
  AT=new double[]{0,G,-28};ATO=AT.clone();
  for(int i=0;i<11;i++){Mob m=new Mob();double a=i*Math.PI*2/11+.3,r=8.5+(i*37%6);m.x=m.xo=Math.cos(a)*r*1.5;m.z=m.zo=-6+Math.sin(a)*r*1.5;m.y=m.yo=G;mobs.add(m);}}
 static boolean crater=false;static double[] hitAt;static int age=0;static double vy=0;static List<double[]> pieces=new ArrayList<>();static int nx=0;static final double RAD=10.5;
 public void step(int n){double t=n/20.0;ATO=AT.clone();trauma=Math.max(0,trauma-.045f);
  for(int i=0;i<w.length;i++)for(int j=0;j<Y1;j++)for(int k=0;k<Z1-Z0;k++){heatO[i][j][k]=heat[i][j][k];heat[i][j][k]=Math.max(0,heat[i][j][k]-Melt.COOL);}
  DragonMotion m=motion;m.bulk=DragonTuning.SCALE/2.2f;m.air=false;m.slam=false;m.slamAge=0;m.settle=0;m.act=0;m.shock=0;m.roar=-1;m.breath=false;m.rest=t<WAKE?2:0;m.speed=0;m.rise=0;m.aimYaw=12*(float)Math.sin(t*1.1);m.aimPitch=6;
  fx.fields.clear();fx.victims.clear();fx.comets.clear();
  if(t>STRETCH&&t<STRETCH+3.1)m.act=DragonMotion.STRETCH;
  if(t>WALK&&t<STOP){double v=.3*ss(WALK,WALK+.5,t)*(1-ss(STOP-.5,STOP,t));AT[2]+=v;m.speed=v;m.aimYaw=5;}
  double shock=(t-EMP)*20;
  for(Mob b:mobs){b.xo=b.x;b.yo=b.y;b.zo=b.z;if(t>WALK&&t<EMP+.9&&!b.held){double dx=AT[0]-b.x,dz=AT[2]-b.z,l=Math.hypot(dx,dz);if(l>7){b.x+=dx/l*.055;b.z+=dz/l*.055;}}}
  if(shock>=0&&t<EMPEND){int s=(int)shock;m.shock=s+1;FxScene.Field f=field(1,s);fx.fields.add(f);if(s==0)log.append("emp_charge "+t+"\n");
   if(s==DragonTuning.EMP_CHARGE){fx.shock(f.core,18,G);trauma=1;log.append("emp "+t+"\n");}
   if(s>=DragonTuning.EMP_CHARGE)for(Mob b:mobs)if(!b.dead&&Math.hypot(b.x-AT[0],b.z-AT[2])<f.radius){if(!b.held){b.held=true;b.home=b.y+1.3;log.append("zap "+t+"\n");}b.y+=(b.home-b.y)*.2;b.x+=(Q.nextDouble()-.5)*.14;b.z+=(Q.nextDouble()-.5)*.14;if(Q.nextInt(40)==0)log.append("zap "+t+"\n");
     FxScene.Victim v=new FxScene.Victim();v.feet=new double[]{b.x,b.y,b.z};v.wide=.6f;v.high=1.95f;fx.victims.add(v);}
   if(s>DragonTuning.EMP_CHARGE+86)for(Mob b:mobs)if(!b.dead&&Q.nextInt(9)==0){b.dead=true;chip(b);}}
  if(t>=EMPEND)for(Mob b:mobs)b.dead=true;
  if(t>=DIVE&&!crater){int s=(int)Math.round((t-DIVE)*20)+1;if(s==1){AT=new double[]{0,G+FALLH,-6};ATO=AT.clone();log.append("screech "+t+"\n");}m.air=true;m.slam=true;m.slamAge=s;double v=s<=DragonTuning.SLAM_WINDUP?.42-s*.05:-Math.min(DragonTuning.SLAM_SPEED,1.2+(s-DragonTuning.SLAM_WINDUP)*.4);AT[1]+=v;m.rise=v;m.speed=.1;
   if(s>DragonTuning.SLAM_WINDUP)fx.comets.add(comet(1,s));
   if(AT[1]<=G){AT[1]=G;crater=true;hitAt=AT.clone();fx.comets.clear();fx.impact(AT,(float)RAD);trauma=1.3f;log.append("impact "+t+"\n");HIT=t;dig();}}
  if(crater){age++;m.air=false;m.settle=Math.max(0,34-age);m.aimYaw=age>70?25:0;while(nx<pieces.size()&&pieces.get(nx)[3]<=age/7.0){double[] p=pieces.get(nx++);int x=(int)p[0],y=(int)p[1],z=(int)p[2];if(!solid(x,y,z)||y<1)continue;if(p[4]>0)heat[x-X0][y][z-Z0]=(float)p[4];else{int b=w[x-X0][y][z-Z0];w[x-X0][y][z-Z0]=0;if(Q.nextInt(3)==0){double a=Math.atan2(z+.5-hitAt[2],x+.5-hitAt[0]);fx.chips.shatter(x+.5,y+.5,z+.5,b,Math.cos(a)*.9,1.05,Math.sin(a)*.9,Q.nextInt(2)+1,.85);}}}
   for(int k=0;k<9&&!solidAt(0,AT[1]-.1,-6);k++)AT[1]-=.1;}
  if(age==78)log.append("growl "+t+"\n");
  if(t>LASTROAR){int q=(int)Math.round((t-LASTROAR)*20);m.roar=q<36?q:-1;m.aimPitch=-14;if(q==8){double[] o=mouth(pose(t,1));fx.roar(new double[]{o[0]+AT[0],o[1]+AT[1],o[2]+AT[2]},new double[]{0,.3,.95});trauma=1;log.append("roar "+t+"\n");}}
  m.tick();if(m.landed!=0){for(int l=0;l<4;l++)if((m.landed>>l&1)!=0)fx.step(new double[]{AT[0]+(l%2==0?1:-1)*(l<2?19:9.5)*K,AT[1],AT[2]+(l<2?14:-8)*K},.8f);log.append("step "+t+"\n");m.landed=0;}
  fx.tick(Film::solidAt,beams);}
 static void chip(Mob b){fx.chips.spray(b.x,b.y+1,b.z,0,.5,0,14,.9,0);}
 static double[] pt(double x,double y,double z,float p){return new double[]{at(0,p)+x*K,at(1,p)-y*K,at(2,p)-z*K};}
 static FxScene.Field field(float p,double s){FxScene.Field f=new FxScene.Field();f.core=new double[]{at(0,p),at(1,p)+2.4*DragonTuning.SCALE/2.2,at(2,p)};double left=DragonTuning.EMP_CHARGE+DragonTuning.EMP_FIELD-s;
  if(s<DragonTuning.EMP_CHARGE)f.charge=(float)Math.max(.01,s/DragonTuning.EMP_CHARGE);else{f.power=(float)Math.max(0,Math.min(1,left/14));double k=1-Math.min(1,(s-DragonTuning.EMP_CHARGE)/10);f.radius=(float)(18*(1-k*k*k));}
  double[] mo=mouth(motion.pose((float)s,p));mo=new double[]{mo[0]+at(0,p),mo[1]+at(1,p),mo[2]+at(2,p)};f.body=new double[][]{mo,pt(44,-40,-4,p),pt(-44,-40,-4,p),pt(24,-35,-6,p),pt(-24,-35,-6,p),pt(0,-32,-10,p),pt(0,-30,12,p),pt(0,-15,48,p),pt(0,-9,80,p)};return f;}
 static FxScene.Comet comet(float p,double s){FxScene.Comet c=new FxScene.Comet();c.nose=new double[]{at(0,p),at(1,p)+2.6-4,at(2,p)};c.dir=new double[]{0,-1,0};c.power=(float)Math.max(0,Math.min(1,(s-DragonTuning.SLAM_WINDUP)/6));return c;}
 static void dig(){double deep=RAD*.62;int r=(int)Math.ceil(RAD*2);double[] cr=new double[7];for(int i=0;i<7;i++)cr[i]=Math.PI*2*(i+.7*Q.nextDouble())/7;
  for(int x=-r;x<=r;x++)for(int z=-6-r;z<=-6+r;z++)for(int y=1;y<G+5;y++){if(x<X0||x>=X1||z<Z0||z>=Z1)continue;double dx=x+.5,dy=y+.5-G,dz=z+.5+6,fl=Math.hypot(dx,dz),tall=dy/(dy<0?deep:5.5),part=Math.sqrt(fl*fl/RAD/RAD+tall*tall),edge=.8+.28*Melt.noise(x,y,z),off=9;
   if(part>=edge&&fl<RAD*1.9&&dy<.6&&dy>-2.4){double an=Math.atan2(dz,dx)+.22*Math.sin(fl*.9);for(double c:cr)off=Math.min(off,Math.abs(Math.IEEEremainder(an-c,Math.PI*2))*fl);}
   boolean gone=part<edge||off<.62&&dy>-1.3;double gl=gone?0:Math.max(.95-(part-edge)*3.2,off<1.6?.9-.35*off-.25*fl/RAD:0);if(gone||gl>.05)pieces.add(new double[]{x,y,z,Math.max(part,fl/RAD)*.55,gl});}
  pieces.sort(Comparator.comparingDouble(q->q[3]));}
 /** Things that must follow the exact moment of the frame. */
 public void extra(float p){
  if(!fx.fields.isEmpty()){double s=motion.shock-1-(1-p);fx.fields.set(0,field(p,Math.max(0,s)));}
  if(!fx.comets.isEmpty())fx.comets.set(0,comet(p,motion.slamAge-1+p));
  int vi=0;for(Mob b:mobs){if(b.dead)continue;double x=b.xo+(b.x-b.xo)*p,y=b.yo+(b.y-b.yo)*p,z=b.zo+(b.z-b.zo)*p;if(b.held&&vi<fx.victims.size())fx.victims.get(vi++).feet=new double[]{x,y,z};
   double j=b.held?.25*Math.sin(x*90+z*70):0;bx(x-.12+j*.3,y+.37,z,.23,.75,.25,.35f,.35f,.75f);bx(x+.13-j*.3,y+.37,z,.23,.75,.25,.35f,.35f,.75f);bx(x,y+1.12,z,.5,.75,.27,.25f,1f,1f);bx(x+j*.2,y+1.75,z,.5,.5,.5,.5f,1f,.45f);bx(x-.37,y+1.3+j*.4,z,.22,.7,.25,.5f,1f,.45f);bx(x+.37,y+1.3-j*.4,z,.22,.7,.25,.5f,1f,.45f);}}
 static void bx(double x,double y,double z,double a,double b,double c,float r,float g,float bl){for(int[] n:S){float[] p=new float[12];for(int i=0;i<4;i++){int u=i==1||i==2?1:-1,v=i>=2?1:-1;double[] q=n[0]!=0?new double[]{n[0],u,v}:n[1]!=0?new double[]{u,n[1],v}:new double[]{u,v,n[2]};System.arraycopy(rel(x+q[0]*a/2,y+q[1]*b/2,z+q[2]*c/2),0,p,i*3,3);}float l=light(n[0],n[1],n[2])*NIGHT*1.3f;put(p,UV,2,0,r*l,g*l,bl*l,1,1);}}
 public double[][] camera(double t){double[] c,at;double f=60;
  if(t<STRETCH-.1){double k=ss(0,STRETCH,t);c=new double[]{15-3*k,G+7.5-1.5*k,-21+4*k};at=new double[]{1.2,G+1.4+2*k,-28};f=56;}
  else if(t<WALK-.1){double k=ss(STRETCH,WALK,t);c=new double[]{-13-3*k,G+4.5+k,-14-2*k};at=new double[]{0,G+4.2,-27};f=66;}
  else if(t<STOP+.2){double k=(t-WALK)/(STOP-WALK);double z=ATO[2];c=new double[]{12,G+2.2,z+8-5*k};at=new double[]{0,G+3.4,z+1};f=62;}
  else if(t>EMP+2.5&&t<EMP+4.9){Mob b=mobs.get(4);double k=(t-EMP-2.5)/2.4;c=new double[]{b.x-5.5+k,G+1.3+.5*k,b.z+5.5};at=new double[]{b.x+1.2,G+2.6,b.z-2};f=62;}
  else if(t<DIVE){double k=ss(STOP,DIVE,t);c=new double[]{-22-4*k,G+6+7*k,-6+23-3*k};at=new double[]{0,G+5,-6};f=68;}
  else if(t<HIT-.32){c=new double[]{-15,ATO[1]-13,6};at=new double[]{0,ATO[1]+1.5,-6};f=72;}
  else{double k=ss(HIT,END,t);c=new double[]{-27+5*k,G+7+9*k,20-6*k};at=new double[]{0,G+5-6*k+(crater?0:Math.max(0,ATO[1]-G)*.35),-6};f=74;}
  return new double[][]{c,at,{f}};}
}
