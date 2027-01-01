import com.proxydeniqa.dragonphone.Melt;import com.proxydeniqa.dragonphone.DragonTuning;
import com.proxydeniqa.dragonphone.client.*;
import java.io.*;import java.nio.*;import java.util.*;
/** Demo scene for the preview: runs the mod's own beam, melt, debris and pose code. */
public class Film{
 static final int FPS=30;static double END=28.2;
 /** Second film (Show.java) plugs in here. */
 interface Stage{void step(int n);double[][] camera(double t);void extra(float part);}static Stage STAGE=null;static double[] AT={0,0,0},ATO={0,0,0};static int FLOOR=0;static boolean INSIDE=false;
 static int X0=-24,X1=24,Y1=26,Z0=22,Z1=62;
 static byte[][][] w=new byte[X1-X0][Y1][Z1-Z0];static float[][][] heat=new float[X1-X0][Y1][Z1-Z0],heatO=new float[X1-X0][Y1][Z1-Z0];
 static boolean solid(int x,int y,int z){if(y<0)return true;if(x<X0||x>=X1||y>=Y1||z<Z0||z>=Z1)return false;return w[x-X0][y][z-Z0]!=0;}
 static boolean solidAt(double x,double y,double z){return solid((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z));}
 static ByteBuffer buf=ByteBuffer.allocate(1<<27).order(ByteOrder.LITTLE_ENDIAN);static int count;
 static double[] cam=new double[3];
 static void put(float[] p,float[] uv,int tex,int mode,float r,float g,float b,float a0,float a1){for(float f:p)buf.putFloat(f);for(float f:uv)buf.putFloat(f);buf.putFloat(tex);buf.putFloat(mode);buf.putFloat(r);buf.putFloat(g);buf.putFloat(b);buf.putFloat(a0);buf.putFloat(a1);count++;}
 static final float[] NOUV=new float[8];
 static float light(float nx,float ny,float nz){return ny>.5?1f:ny<-.5?.5f:Math.abs(nz)>Math.abs(nx)?.8f:.62f;}
 static final float NIGHT=.62f;
 static float ss(double a,double b,double t){double x=Math.max(0,Math.min(1,(t-a)/(b-a)));return (float)(x*x*(3-2*x));}
 static float[] rel(double x,double y,double z){return new float[]{(float)(x-cam[0]),(float)(y-cam[1]),(float)(z-cam[2])};}
 static final float K=DragonTuning.SCALE/16;static double at(int i,float p){return ATO[i]+(AT[i]-ATO[i])*p;}
 // timeline, seconds
 static final double ROAR=.5,PRESS=2.4,OFF=PRESS+(Melt.CHARGE+Melt.GROW+28)/20.0;
 static float beamTicks(double t){return (float)((t-PRESS)*20);}
 static boolean on(double t){return t>=PRESS&&t<OFF;}
 static float power(double t){return Melt.power(beamTicks(Math.min(t,OFF)));}
 static float kick(double t){double f=t-PRESS-Melt.CHARGE/20.0;return f<0?0:(float)Math.exp(-f*3.2)*ss(0,.06,f);}
 static DragonMotion motion=new DragonMotion();static FxScene fx=new FxScene();static FxMesh molten=new FxMesh();static List<FxScene.Beam> beams=new ArrayList<>();
 static DragonPose pose(double t,float part){return motion.pose((float)(t*20),part);}
 static FxScene.Beam beamAt(double[] m,double t,boolean strict){FxScene.Beam b=new FxScene.Beam();b.from=m;float bt=beamTicks(t);b.hit=cast(m,aim(t));b.to=hit.clone();b.normal=nor.clone();
  if(on(t)&&bt<Melt.CHARGE)b.charge=Math.max(.001f,bt/Melt.CHARGE);else if(on(t))b.fade=Math.min(1,(bt-Melt.CHARGE)/2+.3f);else if(t>=OFF)b.fade=(float)Math.max(0,1-(t-OFF)*20/Melt.FADE);b.power=power(t);return b;}
 static float mix(float a,float b,float t){return a+(b-a)*t;}
 static double[] aim(double t){double k=ss(PRESS+1,OFF,t);return new double[]{-4+8*k,8+1.6*Math.sin(k*3),30};}
 static float[] angles(double t){double[] a=aim(t);return new float[]{(float)Math.toDegrees(Math.atan2(a[0],a[2])),(float)(-Math.toDegrees(Math.atan2(a[1]-8.6,a[2]-6)))};}
 static final MeltGeometry.World WORLD=new MeltGeometry.World(){public float heat(int x,int y,int z){if(y<0||x<X0||x>=X1||y>=Y1||z<Z0||z>=Z1)return 0;return mix(heatO[x-X0][y][z-Z0],heat[x-X0][y][z-Z0],PART);}public boolean solid(int x,int y,int z){return Film.solid(x,y,z);}};static float PART;
 static double[] mouth(DragonPose p){float[] m=CyberGeometry.mouth(p);return new double[]{m[0]*K,-m[1]*K,-m[2]*K};}
 static double[] hit=new double[3];static float[] nor={0,0,-1};
 static double[] last=new double[3];static boolean cast(double[] m,double[] a){boolean ok=false;double dx=a[0]-m[0],dy=a[1]-m[1],dz=a[2]-m[2],l=Math.sqrt(dx*dx+dy*dy+dz*dz);dx/=l;dy/=l;dz/=l;double x=m[0],y=m[1],z=m[2];
  for(int i=0;i<900;i++){double nx=x+dx*.08,ny=y+dy*.08,nz=z+dz*.08;if(solidAt(nx,ny,nz)){int ax=(int)Math.floor(x),ay=(int)Math.floor(y),bx=(int)Math.floor(nx),by=(int)Math.floor(ny);nor=ax!=bx?new float[]{ax-bx,0,0}:ay!=by?new float[]{0,ay-by,0}:new float[]{0,0,-1};ok=true;break;}x=nx;y=ny;z=nz;}
  hit[0]=x;hit[1]=y;hit[2]=z;return ok;}
 static double[] bp=new double[3];static float trauma=0;static Random R=new Random(3);static StringBuilder log=new StringBuilder();
 static void destroy(int x,int y,int z,double force){int b=w[x-X0][y][z-Z0];w[x-X0][y][z-Z0]=0;heat[x-X0][y][z-Z0]=0;fx.chips.shatter(x+.5,y+.5,z+.5,b,-.1,.15,-1,3,force);}
 static void tick(int n){if(STAGE!=null){STAGE.step(n);return;}double t=n/20.0;int ra=(int)Math.round((t-ROAR)*20);
  motion.air=false;motion.bulk=DragonTuning.SCALE/2.2f;motion.breath=on(t);motion.beamAge=on(t)?(int)beamTicks(t):0;motion.roar=ra>=0&&ra<34?ra:-1;
  boolean aimed=t>PRESS-.7&&t<OFF+.6;float[] an=angles(t);motion.aimYaw=aimed?an[0]:22*(float)Math.sin(t*1.3);motion.aimPitch=aimed?an[1]:5+6*(float)Math.sin(t*.9+2);motion.tick();
  DragonPose p=pose(t,1);double[] m=mouth(p);if(cast(m,aim(t))&&on(t))last=hit.clone();
  if(ra==8){double yy=Math.toRadians(p.yaw());fx.roar(m,new double[]{Math.sin(yy)*.95,.25,Math.cos(yy)*.95});trauma=.8f;}
  if(motion.venting()>.3f&&n%2==0)for(int k=-1;k<2;k+=2)fx.vent(k*5.4*K+k*.3,(29+8)*K,-20*K,k*.12,.16,-.35,motion.venting());
  for(int i=0;i<w.length;i++)for(int j=0;j<Y1;j++)for(int k=0;k<Z1-Z0;k++){heatO[i][j][k]=heat[i][j][k];heat[i][j][k]=Math.max(0,heat[i][j][k]-Melt.COOL);}
  if(on(t)&&Melt.stage(power(t))>stage){stage=Melt.stage(power(t));double[] a=aim(t);double l=Math.sqrt(sq(a[0]-m[0])+sq(a[1]-m[1])+sq(a[2]-m[2]));fx.surge(m,new double[]{(a[0]-m[0])/l,(a[1]-m[1])/l,(a[2]-m[2])/l},stage);log.append("surge "+t+" "+stage+"\n");trauma=.8f;}
  float bt=beamTicks(t);boolean fire=on(t)&&bt>=Melt.CHARGE;trauma=Math.max(0,trauma-.045f);
  if(fire){float pw=power(t);if(bt<Melt.CHARGE+1){trauma=1;double[] a=aim(t);double l=Math.sqrt(sq(a[0]-m[0])+sq(a[1]-m[1])+sq(a[2]-m[2]));fx.fire(m,new double[]{(a[0]-m[0])/l,(a[1]-m[1])/l,(a[2]-m[2])/l});}trauma=Math.max(trauma,.22f+.38f*pw);
   double hd[]={hit[0]-m[0],hit[1]-m[1],hit[2]-m[2]},hl=Math.sqrt(sq(hd[0])+sq(hd[1])+sq(hd[2]));int r=(int)Math.ceil(Math.max(Melt.reach(pw)*Melt.edge(pw),Melt.BACK));int hx=(int)Math.floor(hit[0]),hy=(int)Math.floor(hit[1]),hz=(int)Math.floor(hit[2]);int broken=0;
   for(int x=hx-r;x<=hx+r;x++)for(int y=hy-r;y<=hy+r;y++)for(int z=hz-r;z<=hz+r;z++){if(y<0||!solid(x,y,z))continue;double d=Melt.distance(x+.5-hit[0],y+.5-hit[1],z+.5-hit[2],hd[0]/hl,hd[1]/hl,hd[2]/hl,Melt.BACK);
     float g=Melt.heat(pw,d,w[x-X0][y][z-Z0]==1?1.5f:.6f,x,y,z);float hard=w[x-X0][y][z-Z0]==1?1.5f:.6f;if(g<=0){float rim=Melt.rim(pw,d)*(.5f+.6f*Melt.noise(x,y,z));if(rim>heat[x-X0][y][z-Z0])heat[x-X0][y][z-Z0]=Math.min(rim,heat[x-X0][y][z-Z0]+.05f+Melt.COOL);continue;}float was=heat[x-X0][y][z-Z0];float h=heat[x-X0][y][z-Z0]+=g+Melt.COOL;if(!Melt.breaks(pw,hard))heat[x-X0][y][z-Z0]=Math.max(Math.min(was,1),Math.min(h,Melt.glowLimit(pw,hard)));else if(h>=1&&broken<Melt.BREAKS_PER_TICK){destroy(x,y,z,.22+.4*pw);broken++;}else heat[x-X0][y][z-Z0]=Math.min(1,h);}
   if(broken>0)log.append("shatter ").append(t).append(' ').append(broken).append('\n');
   }
  if(n==(int)Math.round(OFF*20)){trauma=1.3f;hit=last.clone();double hd[]={hit[0]-m[0],hit[1]-m[1],hit[2]-m[2]},hl=Math.sqrt(sq(hd[0])+sq(hd[1])+sq(hd[2]));for(int i=0;i<3;i++){hd[i]/=hl;}for(int i=0;i<3;i++)bp[i]=m[i]+hd[i]*Math.max(6,Math.min(hl,20));int r=30,cnt=0;int hx=(int)hit[0],hy=(int)hit[1],hz=(int)hit[2];for(int x=hx-r;x<=hx+r;x++)for(int y=Math.max(0,hy-r);y<=hy+r;y++)for(int z=hz-r;z<=hz+r;z++){if(!solid(x,y,z)||x<X0||x>=X1||y>=Y1||z<Z0||z>=Z1)continue;double d=Melt.distance(x+.5-hit[0],y+.5-hit[1],z+.5-hit[2],hd[0],hd[1],hd[2],Melt.BURST_BACK);double e=Melt.BURST_RADIUS*(.62+.38*Melt.noise(x,y,z));if(d<e){cnt++;int b=w[x-X0][y][z-Z0];w[x-X0][y][z-Z0]=0;heat[x-X0][y][z-Z0]=0;if(R.nextInt(4)==0)fx.chips.shatter(x+.5,y+.5,z+.5,b,-hd[0],.25-hd[1],-hd[2],1,1.15);}else if(d<e+2)heat[x-X0][y][z-Z0]=(float)Math.min(1,1-(d-e)/2.3);}
   fx.burst(bp,new double[]{-hd[0],-hd[1],-hd[2]},0);log.append("burst "+cnt+"\n");}
  beams.clear();if(t>=PRESS&&t<OFF+Melt.FADE/20.0)beams.add(beamAt(mouth(pose(t,1)),t,true));fx.tick(Film::solidAt,beams);}
 static double sq(double a){return a*a;}
 static void cube(double cx,double cy,double cz,float s,float a,int tex){float c=(float)Math.cos(a),n=(float)Math.sin(a),h=s/2;float[][] v=new float[8][];for(int i=0;i<8;i++){float x=(i&1)==0?-h:h,y=(i&2)==0?-h:h,z=(i&4)==0?-h:h;float y2=y*c-z*n,z2=y*n+z*c;float x2=x*c+z2*n,z3=z2*c-x*n;v[i]=rel(cx+x2,cy+y2,cz+z3);}
  int[][] f={{0,1,3,2},{4,5,7,6},{0,1,5,4},{2,3,7,6},{0,2,6,4},{1,3,7,5}};float[] sh={.8f,.8f,.5f,1,.62f,.62f};for(int k=0;k<6;k++){float[] p=new float[12];for(int i=0;i<4;i++)System.arraycopy(v[f[k][i]],0,p,i*3,3);put(p,UV,tex,0,sh[k]*NIGHT,sh[k]*NIGHT,sh[k]*NIGHT,1,1);}}
 static final float[] UV={0,0,1,0,1,1,0,1};
 static final int[][] S={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
 static void face(int x,int y,int z,int[] n,int tex,float l){float[] p=new float[12];for(int i=0;i<4;i++){float a=i==1||i==2?1:0,b=i>=2?1:0;float[] q=rel(x+(n[0]!=0?(n[0]>0?1:0):a),y+(n[1]!=0?(n[1]>0?1:0):n[0]!=0||n[2]!=0?1-b:b),z+(n[2]!=0?(n[2]>0?1:0):n[0]!=0?a:b));System.arraycopy(q,0,p,i*3,3);}put(p,UV,tex,0,l,l,l,1,1);}
 static void tint(int x,int y,int z,int[] n,int b){int at=buf.position();face(x,y,z,n,b==4?3:4,NIGHT*light(n[0],n[1],n[2]));float v=.75f+.5f*Melt.noise(x,y,z);float[] c=b==4?new float[]{.62f,.5f,.55f}:new float[]{.55f*v,.75f*v,.95f*v};for(int i=0;i<3;i++)buf.putFloat(at+(22+i)*4,buf.getFloat(at+(22+i)*4)*c[i]);}
 static boolean near(int x,int y,int z){for(int[] n:S)if(WORLD.heat(x+n[0],y+n[1],z+n[2])>.05f)return true;return false;}
 static void frame(int f,OutputStream o,float part,double t)throws IOException{
  buf.clear();count=0;molten.clear();buf.position(HEAD);
  // cuts: wide side view, close on the head while charging, low behind the wall-side, wide again
  double[] c,at;double fov=62;double cs=PRESS-.15,ce=PRESS+.75,cm=PRESS+7.5,cx=OFF+1.7;
  if(STAGE!=null){double[][] v=STAGE.camera(t);c=v[0];at=v[1];fov=v[2][0];}
  else if(t<cs){double k=ss(0,cs,t);c=new double[]{-15+3*k,4.5+k,13+2*k};at=new double[]{0,5.6,3};}
  else if(t<ce){double k=(t-cs)/(ce-cs);c=new double[]{-7.5+1.2*k,7.2,17-1.2*k};at=new double[]{0,7.6,6.5};fov=58-10*k;}
  else if(t<cm){double k=ss(ce,cm,t);c=new double[]{-21+2*k,8.5+1.5*k,8-3*k};at=new double[]{0,7.6,15.5};fov=70+10*Math.exp(-(t-ce)*4);}
  else if(t<cx){double k=ss(cm,cx,t);c=new double[]{17-2*k,4+1.5*k,12-4*k};at=new double[]{-1,8,24};fov=74+(t>OFF?9*Math.exp(-(t-OFF)*4):0);}
  else{double k=ss(cx,END,t);c=new double[]{-17+4*k,11+2*k,-2-3*k};at=new double[]{2,7.4,20};fov=66;}
  double tr=Math.max(0,trauma-.045*part);tr*=tr;double tt=t*20;c[0]+=tr*.55*Math.sin(tt*3.1);c[1]+=tr*.5*Math.sin(tt*3.9+1);cam=c;
  double[] d={at[0]-c[0],at[1]-c[1]+tr*.7*Math.sin(tt*2.7),at[2]-c[2]};double l=Math.sqrt(d[0]*d[0]+d[1]*d[1]+d[2]*d[2]);for(int i=0;i<3;i++)d[i]/=l;
  double[] r={-d[2],0,d[0]};l=Math.hypot(r[0],r[2]);r[0]/=l;r[2]/=l;double[] u={r[1]*d[2]-r[2]*d[1],r[2]*d[0]-r[0]*d[2],r[0]*d[1]-r[1]*d[0]};
  double ro=tr*.05*Math.sin(tt*2.3),cr=Math.cos(ro),sr=Math.sin(ro);double[] r2=new double[3],u2=new double[3];for(int i=0;i<3;i++){r2[i]=r[i]*cr+u[i]*sr;u2[i]=u[i]*cr-r[i]*sr;}
  // ground
  if(STAGE==null)for(int x=-46;x<46;x++)for(int z=-26;z<Z1;z++){if(solid(x,0,z))continue;double dd=sq(x-c[0])+sq(z-c[2]);if(dd>3400)continue;face(x,-1,z,S[2],4,NIGHT);}
  else STAGE.extra(part);
  float time=(float)(t*20);
  for(int x=X0;x<X1;x++)for(int y=0;y<Y1;y++)for(int z=Z0;z<Z1;z++){int b=w[x-X0][y][z-Z0];if(b==0)continue;
   for(int[] n:S)if(!solid(x+n[0],y+n[1],z+n[2])){if(b>3){tint(x,y,z,n,b);continue;}int tex=b==1?2:b==2?3:n[1]>0?4:n[1]<0?3:5;face(x,y,z,n,tex,NIGHT*light(n[0],n[1],n[2]));}
   PART=part;if(WORLD.heat(x,y,z)>.005f)MeltGeometry.block(x,y,z,c,WORLD,molten);}
  DragonPose p=pose(t,part);
  CyberGeometry.Sink DS=(q,uv,nx,ny,nz,sh,gl)->{float[] v=new float[12];for(int i=0;i<4;i++){float[] e=rel(at(0,part)+q[i*3]*K,at(1,part)-q[i*3+1]*K,at(2,part)-q[i*3+2]*K);System.arraycopy(e,0,v,i*3,3);}float li=sh*(gl+(1-gl)*NIGHT)*Math.min(1,.55f+.45f*Math.max(0,-ny*.75f+nx*-.35f-nz*.3f+.25f));put(v,uv.clone(),0,0,li,li,li,1,1);};if(INSIDE)CyberGeometry.inside(p,DS);else CyberGeometry.build(p,DS);
  // rider in the saddle: plain boxes
  for(Chips.Chip q:fx.chips.chunks)cube(q.x(part),q.y(part),q.z(part),q.size(part),q.turn+q.spin*part,q.what==1?2:3);
  double[] m=mouth(p);if(STAGE==null)beams.clear();if(STAGE==null&&t>=PRESS&&t<OFF+Melt.FADE/20.0){double[] sv=hit.clone();float[] sn=nor;FxScene.Beam b=beamAt(m,t,false);if(t>=OFF){b.to=endHit;}else endHit=b.to;beams.add(b);hit=sv;nor=sn;}
  FxScene.Beam b=fx.build(c,time,part,beams);
  int quads=count;for(FxMesh e:new FxMesh[]{molten,fx.ribbons,fx.balls,fx.streaks,fx.puffs,fx.domes})for(int i=0;i<e.size;i++)buf.putFloat(e.data[i]);
  int end=buf.position();buf.position(0);buf.putFloat(quads).putFloat(molten.vertices()).putFloat(fx.ribbons.vertices()).putFloat(fx.balls.vertices()).putFloat(fx.streaks.vertices()).putFloat(fx.puffs.vertices());
  double F=1/Math.tan(Math.toRadians(fov)/2),AS=16/9.0,nz=.1,fz=500;double[][] rows={{r2[0]*F/AS,r2[1]*F/AS,r2[2]*F/AS,0},{u2[0]*F,u2[1]*F,u2[2]*F,0},{d[0]*(fz+nz)/(fz-nz),d[1]*(fz+nz)/(fz-nz),d[2]*(fz+nz)/(fz-nz),-2*fz*nz/(fz-nz)},{d[0],d[1],d[2],0}};
  for(int q=0;q<4;q++)for(int w2=0;w2<4;w2++)buf.putFloat((float)rows[w2][q]);
  buf.putFloat(time).putFloat((float)(c[0]%128)).putFloat((float)(c[1]%128)).putFloat((float)(c[2]%128));
  boolean live=b!=null&&b.charge<=0&&b.fade>0;float[] a=b==null?new float[3]:rel(b.from[0],b.from[1],b.from[2]),e2=b==null?new float[3]:rel(b.to[0],b.to[1],b.to[2]);
  for(float v:a)buf.putFloat(v);for(float v:e2)buf.putFloat(v);buf.putFloat(live?Melt.width(b.power,b.giant)*(.5f+.5f*b.fade):0).putFloat(b==null?0:b.power).putFloat(live?b.fade:0).putFloat(fx.beamLight).putFloat(fx.dark).putFloat(fx.warp);
  for(float[] q:new float[][]{fx.lights,fx.lightColors,fx.shocks,fx.shockInfo,fx.smokeLight,fx.smokeColor})for(float v:q)buf.putFloat(v);
  buf.putFloat(432,fx.domes.vertices());o.write(buf.array(),0,end);}
 static final int HEAD=480;static double[] endHit=new double[3];static int stage=0;
 public static void main(String[] a)throws Exception{if(a.length>0&&a[0].equals("board")){Board.setup();a=new String[0];}else if(a.length>0&&a[0].equals("trailer")){Trailer.setup();a=new String[0];}else if(a.length>0&&a[0].equals("show")){Show.setup();a=new String[0];}else
  for(int x=X0;x<X1;x++)for(int z=Z0;z<Z1;z++){double h=11+(z-Z0)*.45+3.5*Math.sin(x*.21+1)+2*Math.sin(x*.5+z*.3)+Melt.noise(x/3,7,z/3)*2;for(int y=0;y<Math.min(Y1,h);y++){double front=Z0+2.5+1.6*Math.sin(x*.33+y*.27)+Math.abs(x)*.12+y*.12+Melt.noise(x/2,y/2,3)*1.7;if(z<front)continue;w[x-X0][y][z-Z0]=(byte)(y>=h-1?3:y>=h-3?2:1);}}
  int only=a.length>0?Integer.parseInt(a[0]):-1;OutputStream o=new BufferedOutputStream(System.out,1<<20);int done=0;tick(0);
  for(int f=0;f<END*FPS;f++){double t=f/(double)FPS;Board.F=f;int n=(int)Math.floor(t*20+1e-6);while(done<n+1){done++;tick(done);}float part=(float)(t*20-n);if(only<=0||f%only==0)frame(f,o,part,t);}
  o.flush();try(FileWriter q=new FileWriter("/tmp/fx_log.txt")){q.write(log.toString());}}
}
