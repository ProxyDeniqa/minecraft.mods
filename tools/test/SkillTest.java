import com.proxydeniqa.mechforge.*;import com.proxydeniqa.mechforge.client.*;import java.nio.file.*;import java.util.*;
/** Приёмы и ядра: у каждой детали свой приём, тексты на месте, позы без NaN и рывков, ракеты попадают. bash tools/test/run.sh */
public class SkillTest{static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 public static void main(String[] a)throws Exception{Random r=new Random(8);
  // старый робот читается как Импульс, ядро не портит соседние слоты
  for(int i=0;i<50000;i++){int p=0;for(int s=0;s<Build.SLOTS;s++)p|=r.nextInt(Build.options(s))<<s*4;Build b=Build.of(p,r.nextInt(1<<24),1,2,3);ok(b.parts()==p,"слоты");for(int s=0;s<Build.SLOTS;s++){ok(b.slot(s)==(p>>s*4&15),"слот "+s);Build c=b.with(s,0);for(int k=0;k<Build.SLOTS;k++)ok(c.slot(k)==(k==s?0:b.slot(k))&&c.level(k)==b.level(k),"with "+s);if(s!=Build.EMPTY&&b.level(s)<5)ok(b.raised(s).level(s)==b.level(s)+1,"уровень "+s);}}
  ok(Build.of(0x2331222,0,0,0).corePart()==Build.Core.PULSE,"старые роботы");
  // каждый приём кому-то достаётся и ровно на своей клавише
  Set<Skill> seen=new HashSet<>();for(int key=0;key<4;key++){int slot=Skill.slot(key);ok(Skill.key(slot)==key,"клавиша");for(int o=0;o<Build.options(slot);o++){Skill s=Skill.of(Build.DEFAULT.with(slot,o),key);ok(s.key==key&&(seen.add(s)),"повтор "+s);ok(s.cooldown>s.busy||key==3,"перезарядка "+s);}}ok(seen.size()==Skill.values().length,"лишний приём");
  // тексты
  for(String l:new String[]{"ru_ru","en_us"}){String j=Files.readString(Path.of(a[0],l+".json"));List<String> want=new ArrayList<>();for(Skill s:Skill.values()){want.add("skill.mechforge."+s.id());want.add("skill.mechforge."+s.id()+".text");}for(int s=0;s<Build.SLOTS;s++){if(s==Build.EMPTY)continue;want.add("menu.mechforge.slot"+s);for(int o=0;o<Build.options(s);o++){want.add("part.mechforge."+s+"."+Build.part(s,o));want.add("tip.mechforge."+s+"."+Build.part(s,o));}}for(String k:want)ok(j.contains("\""+k+"\":"),l+": нет "+k);}
  // все приёмы на случайных роботах: поза конечна, суставы не вылетают, после приёма всё возвращается
  float jump=0;String worst="";int runs=0;for(int n=0;n<400;n++){int p=0;for(int s=0;s<Build.SLOTS;s++)p|=r.nextInt(Build.options(s))<<s*4;Build b=Build.of(p,r.nextInt(1<<24),1,2,3);for(int key=0;key<4;key++){Skill k=Skill.of(b,key);MechMotion m=new MechMotion();m.build=b;m.piloted=true;m.aim=r.nextInt(80)-40;m.charge=r.nextFloat();MechPose was=null;runs++;
    for(int t=0;t<200;t++){int age=t-30;boolean on=age>=0&&age<=k.busy;m.skill=on?k:null;m.skillAge=on?age:-1;m.siege=k==Skill.SIEGE&&age>=0&&age<90;if(k==Skill.HARPOON&&age>=6&&age<44)m.fired=2;m.air=k==Skill.LEAP&&age>5&&age<34;m.rise=m.air?1.6-.08*(age-5):0;m.tick();MechPose q=m.pose(t,1);
     for(float f:new float[]{q.raise[0],q.raise[1],q.bend[0],q.bend[1],q.out[0],q.out[1],q.lean,q.twistHit,q.squash,q.siege,q.pods,q.whirl})ok(Float.isFinite(f)&&Math.abs(f)<260,k+" тик "+age+" = "+f);ok(Math.abs(q.lean)<62,k+" наклон "+q.lean);
     if(was!=null)for(int h=0;h<2;h++){float d=Math.max(Math.abs(q.raise[h]-was.raise[h]),Math.abs(q.bend[h]-was.bend[h]));if(d>jump){jump=d;worst=k+" тик "+age;}}was=q;
     if(t%23==0){MechGeometry.build(b,q,(xyz,uv,nx,ny,nz,sh,gl,pt)->{for(float f:xyz)ok(Float.isFinite(f)&&Math.abs(f)<400,"вершина "+k);ok(pt>=0&&pt<5,"краска");});MechGeometry.coils(b,q);}}
    ok(was.siege<.02&&was.pods<.02&&was.fired==0&&Math.abs(was.lean)<4,k+" не вернулся: осада "+was.siege+" шахты "+was.pods+" наклон "+was.lean);}}
  ok(jump<95,"рывок "+jump+" "+worst);
  // этап 3: удары новых рук, крик: поза конечна и возвращается
  for(int n=0;n<300;n++){int p=(n%2==0?3:r.nextInt(4))|r.nextInt(3)<<4|(3+n%2)<<8|r.nextInt(3)<<12|r.nextInt(4)<<16|r.nextInt(4)<<20|r.nextInt(3)<<24|r.nextInt(5)<<28;Build b=Build.of(p,r.nextInt(1<<24),1,2,3);MechMotion m=new MechMotion();m.build=b;m.piloted=true;m.aim=r.nextInt(80)-40;for(int t=0;t<200;t++){m.swing=t>20&&t<110?1+(t-20)/b.armsPart().period:m.swing;m.heat=t==60?1:m.heat;m.shock=MechTuning.bursts(b)&&t>=60&&t<60+MechTuning.burstCharge(b)+MechTuning.burstTime(b)?t-60:-1;m.tick();MechPose q=m.pose(t,1);if(t%19==0||t==140){float[] z={0};MechGeometry.build(b,q,(xyz,uv,nx,ny,nz,sh,gl,pt)->{for(float f:xyz)ok(Float.isFinite(f)&&Math.abs(f)<400,"вершина этап 3");});MechGeometry.tips(b,q);}
   }ok(m.heat==0,"клешни не остыли");}
  for(int l=0;l<5;l++){Build b=Build.of(3|3<<8|3<<12,l*0x249249,1,2,3);ok(b.gun()>0&&MechTuning.shockCooldown(b)>MechTuning.burstCharge(b)+MechTuning.burstTime(b),"крик чаще, чем кончается");}
  // ракеты: из-за плеч в бегущую цель
  int hit=0,all=0,longest=0;for(int n=0;n<3000;n++){double g=r.nextDouble()*6.28,d=6+r.nextDouble()*36;double[] goal={Math.cos(g)*d,r.nextDouble()*12-2,Math.sin(g)*d},v={r.nextDouble()*.5-.25,0,r.nextDouble()*.5-.25};Flight f=new Flight(new double[]{2,7,0},new double[]{.26,.85,-.2});all++;while(f.age<Flight.LIFE){for(int i=0;i<3;i++)goal[i]+=v[i];f.step(goal);ok(Double.isFinite(f.at[0]+f.at[1]+f.at[2]),"ракета NaN");if(f.far(goal)<.9){hit++;longest=Math.max(longest,f.age);break;}}}
  ok(hit>all*.98,"ракеты мажут: "+hit+" из "+all);
  System.out.printf("skills ok: приёмов %d, прогонов %d, самый резкий рывок руки %.0f° за тик (%s), ракет попало %d из %d, дольше всех %d тиков%n",seen.size(),runs,jump,worst,hit,all,longest);}}
