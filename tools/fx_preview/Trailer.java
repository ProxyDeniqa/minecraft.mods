import com.proxydeniqa.dragonphone.*;
import com.proxydeniqa.dragonphone.client.*;
import java.util.*;
/** Trailer: sleep, wake, roar, walk, flight, beam, then the shock field and the meteor of Show.java. */
public class Trailer extends Show{
 static final double WAKE=3.0,ROAR=6.6,WALK=9.6,FLY=13.4,BEAM=18.8,FIRE0=BEAM+.5,BURST=FIRE0+6.6,E=27.6,OFF=E-12.3,OUT=39.6;
 static List<Mob> later=new ArrayList<>();
 static void setup(){END=45;X0=-80;X1=80;Z0=-80;Z1=80;Y1=G+36;FLOOR=G;w=new byte[160][Y1][160];heat=new float[160][Y1][160];heatO=new float[160][Y1][160];Random r=new Random(21);
  for(int x=X0;x<X1;x++)for(int z=Z0;z<Z1;z++){double d=Math.hypot(x,z+6),h=G;if(d>25)h+=Math.max(0,(d-25)*.10+1.6*Math.sin(x*.17)+1.5*Math.sin(z*.15+1)+Melt.noise(x/4,3,z/4)*1.5);
   double front=31+3*Math.sin(x*.16)+Math.abs(x)*.10+2.2*Melt.noise(x/3,5,0),c=z>front&&Math.abs(x)<52?Math.min(1,(z-front)/3)*(19+5*Math.sin(x*.12+1)+3*Math.sin(z*.2)+2.5*Melt.noise(x/3,1,z/3))*Math.max(0,1-Math.pow(Math.abs(x)/52.0,3)):0;
   int t=(int)Math.min(Y1-9,Math.max(h,c>1?G+c:h));boolean rock=c>4;for(int y=0;y<t;y++){double lean=rock?(y-G)*.22+1.6*Melt.noise(x/2,y/2,4):0;if(y>=G&&rock&&z<front+lean)continue;w[x-X0][y][z-Z0]=(byte)(y==t-1?3:y>t-4?2:1);}}
  for(int i=0;i<95;i++){int x=X0+4+r.nextInt(152),z=Z0+4+r.nextInt(152);if(Math.hypot(x,z+6)<27||Math.abs(x)<26&&z>0&&z<36||Math.abs(x)<9&&z<0)continue;int y=Y1-1;while(y>0&&!solid(x,y,z))y--;if(y+9>=Y1||w[x-X0][y][z-Z0]!=3)continue;int hh=4+r.nextInt(3);
   for(int k=1;k<=hh;k++)w[x-X0][y+k][z-Z0]=4;for(int a=-2;a<3;a++)for(int b=-2;b<3;b++)for(int k=hh-2;k<=hh+1;k++){int e=k>=hh?1:2;if(Math.abs(a)>e||Math.abs(b)>e||Math.abs(a)==e&&Math.abs(b)==e&&r.nextInt(2)==0)continue;if(!solid(x+a,y+k,z+b))w[x+a-X0][y+k][z+b-Z0]=5;}}
  STAGE=new Trailer();AT=new double[]{0,G,-6};ATO=AT.clone();LASTROAR=OUT+.7-OFF;
  for(int i=0;i<13;i++){Mob m=new Mob();double a=i*Math.PI*2/13+.3,q=9+(i*37%6);m.x=m.xo=Math.cos(a)*q;m.z=m.zo=-6+Math.sin(a)*q;m.y=m.yo=G;later.add(m);}
  motion.rest=2;motion.air=false;motion.bulk=DragonTuning.SCALE/2.2f;motion.aimPitch=6;for(int i=0;i<140;i++)motion.tick();motion.landed=0;}
 static void base(){DragonMotion m=motion;m.air=false;m.slam=false;m.slamAge=0;m.settle=0;m.act=0;m.shock=0;m.roar=-1;m.breath=false;m.beamAge=0;m.rest=0;m.speed=0;m.rise=0;m.turn=0;m.aimYaw=0;m.aimPitch=4;}
 static void warm(int k){for(int i=0;i<k;i++)motion.tick();motion.landed=0;}
 static void cut(double x,double y,double z){AT=new double[]{x,y,z};ATO=AT.clone();fx.clear();trauma=0;}
 static boolean at(double t,double when){return Math.abs(t-when)<.024;}
 static double[] target(double t){double k=ss(FIRE0+1,BURST,t);return new double[]{-7+13*k,G+9+2.2*Math.sin(k*4),36};}
 static double[] m0(float p,double t){double[] o=mouth(pose(t,p));return new double[]{o[0]+at(0,p),o[1]+at(1,p),o[2]+at(2,p)};}
 static double age(double t){double k=(t-FIRE0)*20;return k<Melt.CHARGE?k:Melt.CHARGE+(k-Melt.CHARGE)*3.7;}
 static FxScene.Beam ray(double[] m,double t){FxScene.Beam b=new FxScene.Beam();double a=age(Math.min(t,BURST));b.from=m;b.hit=cast(m,target(t));b.to=hit.clone();b.normal=nor.clone();if(t<BURST&&a<Melt.CHARGE)b.charge=(float)Math.max(.01,a/Melt.CHARGE);else b.fade=t<BURST?(float)Math.min(1,(a-Melt.CHARGE)/6+.3):(float)Math.max(0,1-(t-BURST)*20/Melt.FADE);b.power=Melt.power((float)a);b.giant=GI*(float)ss(FIRE0+3,BURST-.3,t);return b;}
 static final float GI=System.getenv("GIANT")!=null?1:0;static int stage=0;static double[] end=new double[3];
 static void say(String s,double t){log.append(s+" "+t+"\n");}
 @Override public void step(int n){double t=n/20.0;
  if(t>=E-.001){if(at(t,E)){base();cut(0,G,-6);mobs=later;warm(50);}int from=log.length();super.step(n-(int)Math.round(OFF*20));String tail=log.substring(from);log.setLength(from);for(String l:tail.split("\n"))if(!l.isEmpty()){String[] q=l.split(" ");say(q[0],Double.parseDouble(q[1])+OFF);}return;}
  ATO=AT.clone();trauma=Math.max(0,trauma-.045f);DragonMotion m=motion;base();
  for(int i=0;i<w.length;i++)for(int j=0;j<Y1;j++)for(int k=0;k<Z1-Z0;k++){float h=heat[i][j][k];heatO[i][j][k]=h;if(h>0)heat[i][j][k]=Math.max(0,h-Melt.COOL);}
  if(at(t,.3))say("breath",t);if(t<WAKE)m.rest=2;if(at(t,WAKE))say("wake",t);
  if(t>=ROAR&&t<WALK){int q=(int)Math.round((t-ROAR)*20);m.roar=q<40?q:-1;m.aimPitch=-6;if(q==8){fx.roar(m0(1,t),new double[]{0,.12,.99});trauma=1.1f;say("roar",t);}}
  if(at(t,WALK)){cut(0,G,-34);m.speed=.3;warm(20);}
  if(t>=WALK&&t<FLY){AT[2]+=.32;m.speed=.32;m.aimYaw=6*(float)Math.sin(t*2);}
  if(at(t,FLY)){cut(-24,G+17,-66);m.air=true;m.speed=1;warm(60);say("screech",t+.2);}
  if(t>=FLY&&t<BEAM){double k=(t-FLY)/(BEAM-FLY),v=1.0+.55*ss(.3,.8,k);double x=-24+30*ss(.15,.8,k),y=G+17+3*Math.sin(k*5)+13*ss(.45,.85,k);m.rise=y-AT[1];m.turn=(float)(-(x-AT[0])*9);AT[0]=x;AT[1]=y;AT[2]+=v;m.air=true;m.speed=v;m.aimPitch=2;}
  if(at(t,BEAM)){base();cut(0,G,-6);double[] a=target(FIRE0);m.aimYaw=(float)Math.toDegrees(Math.atan2(a[0],a[2]+6));m.aimPitch=0;warm(50);}
  beams.clear();
  if(t>=BEAM){double[] a=target(t);double ml=G+7;m.aimYaw=(float)Math.toDegrees(Math.atan2(a[0],a[2]+6));m.aimPitch=(float)-Math.toDegrees(Math.atan2(a[1]-ml,a[2]));boolean on=t>=FIRE0&&t<BURST;double ag=age(t);int was=(int)age(t-.05);
   if(on){m.breath=true;m.beamAge=was<Melt.CHARGE&&ag>=Melt.CHARGE?Melt.CHARGE:(int)Math.max(1,ag);if(at(t,FIRE0))say("charge",t);
    double[] mo=m0(1,t);boolean solid=cast(mo,a);double hx=hit[0],hy=hit[1],hz=hit[2];double[] d={hx-mo[0],hy-mo[1],hz-mo[2]};double l=Math.sqrt(sq(d[0])+sq(d[1])+sq(d[2]));for(int i=0;i<3;i++)d[i]/=l;
    if(was<Melt.CHARGE&&ag>=Melt.CHARGE){fx.fire(mo,d);trauma=1;say("fire",t);}
    if(ag>=Melt.CHARGE&&solid){end=new double[]{hx,hy,hz};float pw=Melt.power((float)ag);trauma=Math.max(trauma,.2f+.4f*pw);if(Melt.stage(pw)>stage){stage=Melt.stage(pw);fx.surge(mo,d,stage);trauma=.9f;say("surge",t);}
     float gi=GI*(float)ss(FIRE0+3,BURST-.3,t);int r=(int)Math.ceil(Math.max(Melt.reach(pw,gi)*(Melt.edge(pw)-.25*gi),Melt.BACK)),br=0;for(int x=(int)hx-r;x<=hx+r;x++)for(int y=Math.max(G-3,(int)hy-r);y<=hy+r;y++)for(int z=(int)hz-r;z<=hz+r;z++){if(x<X0||x>=X1||y>=Y1||z<Z0||z>=Z1)continue;int b=w[x-X0][y][z-Z0];if(b==0)continue;double q=Melt.distance(x+.5-hx,y+.5-hy,z+.5-hz,d[0],d[1],d[2],Melt.BACK);float hard=b==1?1.5f:b==5?.2f:.6f,g=2.6f*Melt.heat(pw,gi,q,hard,x,y,z),o=heat[x-X0][y][z-Z0];
      if(g<=0){float rim=Melt.rim(pw,q)*(.5f+.6f*Melt.noise(x,y,z));if(rim>o)heat[x-X0][y][z-Z0]=Math.min(rim,o+.12f);continue;}float h=o+g;if(!Melt.breaks(pw,hard))h=Math.max(Math.min(o,1),Math.min(h,Melt.glowLimit(pw,hard)));else if(h>=1&&br<Melt.BREAKS_PER_TICK*(1+3*gi)){w[x-X0][y][z-Z0]=0;heat[x-X0][y][z-Z0]=0;br++;if(br%3==0)fx.chips.shatter(x+.5,y+.5,z+.5,b==1?1:2,-d[0],.15-d[1],-d[2],2,.22+.4*pw);continue;}heat[x-X0][y][z-Z0]=Math.min(1,h);}
     if(br>0&&n%3==0)say("shatter",t);}}
   if(at(t,BURST)){double[] mo=m0(1,t),d={end[0]-mo[0],end[1]-mo[1],end[2]-mo[2]};double l=Math.sqrt(sq(d[0])+sq(d[1])+sq(d[2]));for(int i=0;i<3;i++)d[i]/=l;for(int x=X0;x<X1;x++)for(int y=G;y<Y1;y++)for(int z=10;z<Z1;z++){int b=w[x-X0][y][z-Z0];if(b==0)continue;double q=Melt.distance(x+.5-end[0],y+.5-end[1],z+.5-end[2],d[0],d[1],d[2],Melt.BURST_BACK),e=Melt.BURST_RADIUS*(.62+.38*Melt.noise(x,y,z));if(q<e){w[x-X0][y][z-Z0]=0;heat[x-X0][y][z-Z0]=0;if(Q.nextInt(9)==0)fx.chips.shatter(x+.5,y+.5,z+.5,b==1?1:2,-d[0],.25-d[1],-d[2],1,1.15);}else if(q<e+2)heat[x-X0][y][z-Z0]=(float)Math.min(1,1-(q-e)/2.3);}
     double back=Math.max(0,l-26);fx.burst(new double[]{mo[0]+d[0]*Math.min(l,32),mo[1]+d[1]*Math.min(l,32),mo[2]+d[2]*Math.min(l,32)},new double[]{-d[0],-d[1],-d[2]},G);trauma=1.3f;say("overload",t);}
   if(t>=FIRE0&&t<BURST+.4)beams.add(ray(m0(1,t),t));}
  m.tick();if(m.landed!=0){for(int l=0;l<4;l++)if((m.landed>>l&1)!=0)fx.step(new double[]{AT[0]+(l%2==0?1:-1)*(l<2?19:9.5)*K,AT[1],AT[2]+(l<2?14:-8)*K},.8f);say("step",t);trauma=Math.max(trauma,.32f);m.landed=0;}
  if(m.flapped&&t>=FLY&&t<BEAM)say("flap",t);
  fx.tick(Film::solidAt,beams);}
 static double now;
 @Override public void extra(float p){super.extra(p);if(!beams.isEmpty()&&now<E){double[] sv=hit.clone();float[] sn=nor;FxScene.Beam b=ray(m0(p,now),now);if(now>=BURST)b.to=end;beams.set(0,b);hit=sv;nor=sn;}}
 @Override public double[][] camera(double t){now=t;double[] c,a;double f=55;
  if(t<WAKE-.1){double k=ss(0,WAKE,t);c=new double[]{10.5-2.2*k,G+2.7-.5*k,1.5-1.5*k};a=new double[]{3.6,G+1.5,-6};f=46;}
  else if(t<ROAR-.3){double k=ss(WAKE,ROAR,t);c=new double[]{-9-3*k,G+1.6+.8*k,9-1.5*k};a=new double[]{0,G+2.4+2.4*k,-4};f=60;}
  else if(t<WALK){double k=(t-ROAR)/(WALK-ROAR);c=new double[]{-10.5+1.5*k,G+3.4+.6*k,8.5-1.5*k};a=new double[]{.4,G+6.2,-1.5};f=58+9*Math.exp(-Math.pow((t-ROAR-.7)*2.2,2));}
  else if(t<WALK+1.9){double k=(t-WALK)/1.9;c=new double[]{9.5,G+1,ATO[2]+13-7*k};a=new double[]{0,G+4.6,ATO[2]+2.5};f=70;}
  else if(t<FLY){double k=(t-WALK-1.9)/(FLY-WALK-1.9);c=new double[]{-11+2*k,G+7.5-2*k,ATO[2]-13+3*k};a=new double[]{1,G+3.5,ATO[2]+6};f=62;}
  else if(t<FLY+2.2){double k=(t-FLY)/2.2;c=new double[]{at(0,.5f)+19-3*k,at(1,.5f)-2+5*k,at(2,.5f)+17-11*k};a=new double[]{at(0,.5f),at(1,.5f)+1.5,at(2,.5f)+1};f=66;}
  else if(t<BEAM){double k=(t-FLY-2.2)/(BEAM-FLY-2.2);c=new double[]{at(0,.5f)-7+5*k,at(1,.5f)+8.5-2*k,at(2,.5f)-23+3*k};a=new double[]{at(0,.5f)+1,at(1,.5f)+1,at(2,.5f)+10};f=72+6*k;}
  else if(t<FIRE0+.75){double k=(t-BEAM)/1.25;c=new double[]{-7.5+1.5*k,G+5,11-1.5*k};a=new double[]{-.5,G+6.6,.5};f=60-12*k;}
  else if(t<FIRE0+3){double k=ss(FIRE0+.75,FIRE0+3,t);c=new double[]{-23+3*k,G+8,1-3*k};a=new double[]{-1,G+7,14};f=68+12*Math.exp(-(t-FIRE0-.75)*4);}
  else if(t<FIRE0+4.7){double k=(t-FIRE0-3)/1.7;c=new double[]{17-2*k,G+5+2*k,17};a=new double[]{0,G+10,34};f=72;}
  else{double k=ss(FIRE0+4.7,E,t);c=new double[]{-13-3*k,G+13+2*k,-25-3*k};a=new double[]{1,G+8,22};f=70+(t>BURST?10*Math.exp(-(t-BURST)*4):0);}
  if(t>=OUT){double k=ss(OUT,END,t);c=new double[]{-13+4*k,G+6.5-1.2*k,9-1.5*k};a=new double[]{0,AT[1]+5.4+1.2*k,-3.5};f=56;}
  else if(t>=E)return super.camera(t-OFF);
  return new double[][]{c,a,{f}};}
}
