package com.proxydeniqa.mechforge.client;
import com.proxydeniqa.mechforge.*;import java.util.*;
/** Этап 6: ноги по земле. Стоящая ступня лежит на своём блоке, ноги не растягиваются, корпус не дёргается, на ровном месте всё как раньше. */
public class LegTest{static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 static int[][] map=new int[64][64];static double top(double x,double z){return map[Math.floorMod((int)Math.floor(x),64)][Math.floorMod((int)Math.floor(z),64)];}
 static float[] flat(MechPose p,Build b){List<Float> l=new ArrayList<>();MechGeometry.build(b,p,(x,u,nx,ny,nz,s,g,c)->{for(float v:x)l.add(v);});float[] r=new float[l.size()];for(int i=0;i<r.length;i++)r[i]=l.get(i);return r;}
 public static void main(String[] a){Random r=new Random(3);double worst=0,sum=0,jerk=0;int n=0,bad=0;String who="";
  for(int k=0;k<12;k++){Build b=Build.of(1|(k%3)<<4|(k/3%3)<<12,0,1,2,3);MechMotion m=new MechMotion(),q=new MechMotion();m.ground=(x,z)->0;for(int t=0;t<120;t++){for(MechMotion o:new MechMotion[]{m,q}){o.build=b;o.piloted=true;o.ahead=t<60?.3:0;o.tick();}if(t%7==0){float[] x=flat(m.pose(t,.5f),b),y=flat(q.pose(t,.5f),b);ok(Arrays.equals(x,y),"на ровном месте поза изменилась");}}}
  for(int run=0;run<240;run++){int legs=run/3%3;for(int[] row:map)Arrays.fill(row,0);int kind=run/9%4;for(int x=0;x<64;x++)for(int z=0;z<64;z++)map[x][z]=kind==0?z/2%8<4?z/2%4:3-z/2%4:kind==1?(r.nextInt(5)==0?1:0):kind==2?x>31?1:0:(x/3+z/4)%2;
   Build b=Build.of(1|(run%3)<<4|legs<<12,0,1,2,3);MechMotion m=new MechMotion();m.build=b;m.piloted=true;double K=Build.PIXEL,half=b.torsoPart().wide*K/2,x=32,z=0,sp=run%5==0?0:.12+.36*r.nextDouble(),y=0,climb=0,yo=0,co=0;float sagWas=0,vel=0;boolean first=true;
   for(int t=0;t<260;t++){z+=sp;double h=-99;for(double i=-half;;i=Math.min(half,i+.9)){for(double j=-half;;j=Math.min(half,j+.9)){h=Math.max(h,top(x+i,z+j));if(j>=half)break;}if(i>=half)break;}
    yo=y;co=climb;double up=h-y;y=h;if(!first&&Math.abs(up)>.4)climb-=up;climb=Math.abs(climb)<.01?0:Math.max(-3,Math.min(3,climb*.74));if(first){yo=y;first=false;}
    final double fx=x,fz=z,fy=y,fc=climb;MechMotion.Ground g=(px,pz)->{double w=top(fx+px*K,fz-pz*K);if(w>fy+1.3||w<fy-1.25)w=fy;return (float)((w-fy-fc)/K);};
    m.ahead=sp;m.ground=g;m.hoist=(float)((y+climb-yo-co)/K);m.tick();MechPose p=m.pose(t,1);
    float[] out=flat(p,b);for(float v:out)if(!(Float.isFinite(v)&&Math.abs(v)<400))ok(false,"вершина "+v);
    if(t>8&&!first){float s=p.sag-sagWas;jerk=Math.max(jerk,Math.abs(s-vel));vel=s;}sagWas=p.sag;
    if(t<9)continue;for(int l=0;l<2;l++){float ph=p.step+l*.5f;ph-=Math.floor(ph);boolean plant=sp==0||ph>.06&&ph<.48;if(!plant)continue;float[] s=MechGeometry.stand(b,l);float far=MechGeometry.stepAt(ph)[0]*p.stride*MechGeometry.strideLength(b,p.run);float want=Math.max(-9,Math.min(MechMotion.highest(b),g.at(s[0]+p.side*far,s[1]-p.ahead*far)));double off=Math.abs(want-p.lift[l]);sum+=off;n++;if(off>4)bad++;if(off>worst){worst=off;who=b.torsoPart()+" "+b.legsPart()+" карта "+kind+" тик "+t;}}
   }}
  // походка без скольжения: пока ступня стоит, её место в мире не меняется
  double slip=0,slips=0;int k2=0;for(int c=0;c<9;c++)for(int fast=0;fast<2;fast++){Build b=Build.of(1|(c%3)<<4|(c/3)<<12,0,1,2,3);MechMotion m=new MechMotion();m.build=b;m.piloted=true;m.ground=(px,pz)->0;double v=fast==0?b.walk():b.run(),z=0;double[] was={Double.NaN,0};
   for(int t=0;t<200;t++){m.ahead=v;m.tick();z+=v/Build.PIXEL;MechPose p=m.pose(t,1);if(t<60)continue;for(int l=0;l<1;l++){double ph=p.step-Math.floor(p.step);if(ph<.04||ph>.46){was[0]=Double.NaN;continue;}double at=z+MechGeometry.stepAt((float)ph)[0]*p.stride*MechGeometry.strideLength(b,p.run)*p.ahead;if(!Double.isNaN(was[0])){double s=Math.abs(at-was[0]);slips+=s;slip=Math.max(slip,s);k2++;}was[0]=at;}}}
  ok(slips/k2<.35&&slip<1,"ступни скользят "+slips/k2+" "+slip);System.out.printf("шаг ok: стоящая ступня едет в среднем %.2f единицы за тик, хуже всего %.2f%n",slips/k2,slip);
  ok(sum/n<.8,"ступни мимо земли в среднем на "+sum/n);ok(bad<n*.05,"мимо земли "+bad+" из "+n);ok(jerk<8,"корпус дёргается "+jerk);
  /* единица теперь 1/16 блока, прежние пороги в блоках те же */System.out.printf("legs ok: ступня от блока в среднем %.2f единицы, дальше 4 единиц %.1f%% шагов, рывок корпуса %.1f (худшее %.1f: %s)%n",sum/n,100.*bad/n,jerk,worst,who);}}
