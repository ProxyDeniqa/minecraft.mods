import com.proxydeniqa.mechforge.*;import com.proxydeniqa.mechforge.client.*;import com.proxydeniqa.mechforge.client.fx.*;import java.util.*;
/** Тело по частям: коробки совпадают с моделью, удар попадает куда целились, без ног робот не под землёй, деталь возвращается ровно, стоп-кадр стоит. */
public class LimbTest{static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 static float[] bounds(Build b,MechPose p,int limb){float[] z={1e9f,1e9f,1e9f,-1e9f,-1e9f,-1e9f};for(int k:Limbs.pieces(limb))MechGeometry.part(b,p,k,(xyz,uv,nx,ny,nz,sh,gl,pt)->{for(int i=0;i<12;i++){z[i%3]=Math.min(z[i%3],xyz[i]);z[i%3+3]=Math.max(z[i%3+3],xyz[i]);}});return z;}
 static Build any(Random r){int p=0;for(int s=0;s<Build.SLOTS;s++)p|=r.nextInt(Build.options(s))<<s*4;return Build.of(p,r.nextInt(1<<24),1,2,3);}
 public static void main(String[] a){Random r=new Random(3);int hit=0,all=0;int[] miss=new int[7];
  // числа туда и обратно
  for(int n=0;n<20000;n++){Limbs l=new Limbs();int p=0;for(int i=0;i<7;i++)p|=r.nextInt(16)<<i*4;l.unpack(p);ok(l.packed()==p,"упаковка");}
  for(int n=0;n<1500;n++){Build b=any(r);MechMotion m=new MechMotion();m.build=b;m.piloted=true;for(int t=0;t<30;t++)m.tick();MechPose p=m.pose(1,1);
   for(int l=0;l<7;l++){if(!Limbs.exists(b,l))continue;float[] g=bounds(b,p,l);ok(g[0]<1e8,"пусто "+l);float[] x=Limbs.box(b,l,b.torsoPart().waist,false);double[] c=new double[3],e=new double[3];double off=0;for(int i=0;i<3;i++){c[i]=(g[i]+g[i+3])/2;off=Math.max(off,Math.max(x[i]-c[i],c[i]-x[i+3]));}ok(off<(7),"коробка "+l+" мимо модели на "+off+" "+b);
    // целимся в середину коробки спереди, сбоку или сзади: должна достаться она или то, что её закрывает
    for(int i=0;i<3;i++)c[i]=(x[i]+x[i+3])/2;double g0=l==Limbs.TAIL||l==4||l==5?Math.PI/2+(r.nextDouble()-.5)*1.6:l==1?0+(r.nextDouble()-.5):l==2?Math.PI+(r.nextDouble()-.5):-Math.PI/2+(r.nextDouble()-.5)*1.2;double[] from={c[0]+Math.cos(g0)*60,c[1]+r.nextDouble()*16-4,c[2]+Math.sin(g0)*60},d=new double[3];double len=0;for(int i=0;i<3;i++){d[i]=c[i]-from[i];len+=d[i]*d[i];}for(int i=0;i<3;i++)d[i]/=Math.sqrt(len);int got=Limbs.aim(b,Limbs.FULL,b.torsoPart().waist,false,from,d,r::nextDouble);all++;if(got==l)hit++;else miss[l]++;
    int gone=Limbs.FULL&~(15<<l*4);for(int k=0;k<4;k++)ok(Limbs.aim(b,gone,b.torsoPart().waist,false,from,d,r::nextDouble)!=l,"попал в оторванное");}}
  ok(hit>all*.85,"мажет: "+hit+" из "+all+" "+Arrays.toString(miss));
  // сколько хороших ударов держит деталь
  StringBuilder s=new StringBuilder();for(int l=0;l<7;l++){Limbs b=new Limbs();int k=1;while(!b.hurt(l,9,141))k++;s.append(k).append(' ');ok(k>=3&&k<=9,"деталь "+l+" держит "+k);}
  // любые потери: поза конечна, без ног не под землёй
  float low=0;for(int n=0;n<700;n++){Build b=any(r);MechMotion m=new MechMotion();m.build=b;m.piloted=true;int gone=r.nextInt(128)|(n%2==0?1<<Limbs.LEGS:0);for(int t=0;t<120;t++){if(t>10){m.gone=gone;m.sunk=(gone>>Limbs.LEGS&1)!=0?Math.min(1,(t-10)*.17f):0;}m.ahead=t>50?.1:0;m.swing=n%2==0?0:t/25;if(t%30==0)m.stop(3,1);m.tick();MechPose p=m.pose(t,.5f);if(t<60||t%7!=0)continue;float[] y={9};MechGeometry.build(b,p,(xyz,uv,nx,ny,nz,sh,gl,pt)->{for(int i=0;i<12;i++){ok(Float.isFinite(xyz[i])&&Math.abs(xyz[i])<400,"вершина");if(i%3==1)y[0]=Math.min(y[0],xyz[i]);}});MechGeometry.inside(b,p,(xyz,uv,nx,ny,nz,sh,gl,pt)->{});MechGeometry.ends(b,p);if(n%2==0)low=Math.min(low,y[0]);}}
  ok(low>-9,"корпус под землёй "+low);
  // стоп-кадр: три тика поза не меняется, потом идёт дальше
  {MechMotion m=new MechMotion();m.piloted=true;m.build=Build.DEFAULT;for(int t=0;t<20;t++)m.tick();m.swing=1;for(int t=0;t<8;t++)m.tick();float was=m.pose(0,1).raise[1];m.stop(3,1);for(int t=0;t<3;t++){m.tick();ok(m.pose(0,.5f).raise[1]==was&&m.pose(0,1).raise[1]==was,"стоп-кадр шевелится");}m.tick();m.tick();ok(m.pose(0,1).raise[1]!=was,"не ожил");}
  // возвращается на повёрнутого робота
  for(int n=0;n<40;n++){Bodies w=new Bodies();List<float[]> f=new ArrayList<>();MechGeometry.part(any(r),new MechPose(),4,(xyz,uv,nx,ny,nz,sh,gl,pt)->{float[] z=new float[12];for(int i=0;i<12;i++)z[i]=xyz[i]/8;f.add(z);});Bodies.Body c=w.add(4,f,1);c.move[0]=.3;c.move[1]=.4;c.spin[2]=.2;for(int t=0;t<90;t++)w.tick((x,y,z)->y<0);ok(c.at[1]>-.1,"под землёй");double h=r.nextDouble()*3-1.5;c.homeTurn[1]=Math.sin(h);c.homeTurn[3]=Math.cos(h);for(int t=1;t<=24;t++){c.home[0]=t*.2;w.assemble(t/24f);w.tick((x,y,z)->y<0);}ok(Math.abs(c.at[0]-4.8)<1e-6,"не на месте");ok(Math.abs(Math.abs(c.turn[1]*c.homeTurn[1]+c.turn[3]*c.homeTurn[3])-1)<1e-6,"криво");}
  System.out.printf("limbs ok: попаданий куда целился %d из %d, ударов по 9 до отрыва: %s, ниже земли %.1f%n",hit,all,s,low);}}
