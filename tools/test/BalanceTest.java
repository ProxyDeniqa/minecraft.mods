import com.proxydeniqa.mechforge.*;import java.util.*;
/** Баланс 1.5: босс живёт 30 секунд, цены и чипы, топливо, бур. bash tools/test/run.sh */
public class BalanceTest{static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 // Дракон Края: удар в тело = четверть + 1. Все виды оружия и приёмы сразу, без промахов. capped = с запасом Budget, как в Skills.harm
 static double fight(Build b,boolean capped){Budget q=new Budget();float hp=200;int t=0;for(;hp>0&&t<20000;t++){List<Float> hits=new ArrayList<>();if(t%b.armsPart().period==0)hits.add(b.hit());if(b.tailed()&&t%MechTuning.TAIL_PERIOD==0)hits.add(b.tailDamage());
   if(t%5==0)hits.add(b.gun()/4);if(t%140==70)hits.add(MechTuning.LEAP_DAMAGE*b.force(3));if(t%120==60)hits.add(MechTuning.DASH_DAMAGE*b.force(2));if(t%400<64&&t%5==0)hits.add(MechTuning.ORBIT_DAMAGE*b.coreForce());
   for(float h:hits){if(capped)h=Math.min(h,q.most(1,200,t,true));if(h<.1)continue;float d=h/4+Math.min(h,1);hp-=d;q.took(d);}}return t/20.;}
/** Сила детали в бою, 1 = средняя: урон рук, приёмов и ультимейта против ванильной брони, прочность, скорость. Голова без луча: он зависит от меткости. */
 static double thr(double d,int ar){return d*(1-Math.min(20,Math.max(ar/5.,ar-d/2))/25);}
 static double skill(Build b,Skill s){double a=b.force(2),l=b.force(3),t=b.force(1),c=b.coreForce();return switch(s){case HARPOON->MechTuning.HARPOON_DAMAGE*a;case DASH->MechTuning.DASH_DAMAGE*a;case QUAKE->MechTuning.QUAKE_DAMAGE*a;case VOLLEY->MechTuning.VOLLEY_DAMAGE*3*a;case GRAB->(MechTuning.GRAB_DAMAGE)*a;case HURL->MechTuning.HURL_DAMAGE*2.4*a;
  case LEAP->MechTuning.LEAP_DAMAGE*l*.7;case POUNCE->MechTuning.POUNCE_DAMAGE*l;case ROCKETS->MechTuning.ROCKET_DAMAGE*6*t;case ORBIT->MechTuning.ORBIT_DAMAGE*7*c;case METEORS->MechTuning.METEOR_DAMAGE*4*c;case ICE_AGE->MechTuning.ICE_DAMAGE*c;case TEMPEST->MechTuning.TEMPEST_DAMAGE*9*c;case BLACK_HOLE->(MechTuning.HOLE_DAMAGE*20+MechTuning.HOLE_END)*c;default->0;};}
 static double dps(Build b,int ar,double[] fuel){double out=0,tm=1;
  double dmg=0,f=0;for(int k=0;k<3;k++){Skill s=Skill.of(b,k);double per=Math.max(s.cooldown,1)+s.busy;dmg+=thr(skill(b,s),ar)/per*20;f+=s.cost/per*20;tm-=s.busy/per;}
  double hit=b.hit(),mul=1;if(b.armsPart()==Build.Arms.CLAWS)mul=1.45;if(b.legsPart()==Build.Legs.HEAVY)mul*=1+.5*160/412.;
  double arm=b.armsPart()==Build.Arms.DRILL?thr(hit*mul,ar)*20/b.armsPart().period:thr(hit*mul,ar)*20/b.armsPart().period;dmg+=arm*tm*.85;f+=(b.armsPart()==Build.Arms.CANNONS?MechTuning.CANNON_COST:MechTuning.PUNCH_COST)*20./b.armsPart().period*tm;
  if(MechTuning.bursts(b)){double cd=MechTuning.shockCooldown(b);dmg+=thr(b.gun()*1,ar)*.6;}
  if(b.tailed())dmg+=thr(b.tailDamage(),ar)*20/60.;
  double core=switch(b.corePart()){case STORM->.0;case FLAME->1;default->0;};dmg+=core;
  dmg+=dmg/MechTuning.CHARGE*thr(skill(b,Skill.of(b,3)),ar);if(fuel!=null)fuel[0]=f*b.thrift();return dmg;}
 static void parts(){double[][] sum=new double[8][7];int[][] n=new int[8][7];
  int all=1;for(int s=0;s<8;s++)all*=Build.options(s);for(int p=0;p<all;p++){int q=p,parts=0;int[] o=new int[8];for(int s=0;s<8;s++){o[s]=q%Build.options(s);q/=Build.options(s);parts|=o[s]<<4*s;}Build b=Build.of(parts,0,0,0,0);double d=dps(b,8,null),hp=b.health()/(1-Math.min(20,b.armorPoints()*.55)/25)+(o[1]==1?25:0);if(o[3]==2)hp*=1.2;double f=Math.sqrt(hp*d/(1-(o[7]==4?d*MechTuning.VOID_HEAL/12:0)))*(.7+.3*Math.min(1.2,b.run()/.5));for(int s=0;s<8;s++){sum[s][o[s]]+=f;n[s][o[s]]++;}}
  double mid=0;for(int i=0;i<4;i++)mid+=sum[0][i]/n[0][i]/4;double lo=9,hi=0;String a="",b="";for(int s=0;s<8;s++)for(int i=0;i<Build.options(s);i++){double k=sum[s][i]/n[s][i]/mid;if(k<lo){lo=k;a=Build.part(s,i);}if(k>hi){hi=k;b=Build.part(s,i);}}
  System.out.printf("  детали: слабейшая %s %.0f%%, сильнейшая %s %.0f%% от средней%n",a,lo*100,b,hi*100);ok(lo>.78&&hi<1.25,"деталь выбивается");}
 public static void main(String[] a){Random r=new Random(5);double least=1e9,raw=1e9,most=0;for(int i=0;i<4000;i++){Build b=Build.of(r.nextInt(4)|r.nextInt(3)<<4|r.nextInt(5)<<8|r.nextInt(4)<<12|r.nextInt(4)<<20,r.nextInt(1<<24),1,2,3);double s=fight(b,true);least=Math.min(least,s);most=Math.max(most,s);raw=Math.min(raw,fight(b,false));}
  ok(least>=29.9,"дракон умер за "+least);
  Build d=Build.DEFAULT;ok(d.torsoPart().health==125&&Build.of(0,0,0,0,0).torsoPart().health==95&&Build.of(0x20,0,0,0,0).torsoPart().health==165,"торсы");
  ok(d.drillSize()==1&&Build.of(0x200,4<<6,0,0,0).drillSize()==2,"бур 3 и 5");ok(Math.abs(d.drillTime(1.5f)-5.6)<.1,"бур как алмазная кирка");
  for(int s=0;s<8;s++)for(int o=0;o<Build.options(s);o++){int[] c=Price.part(s,o);boolean none=(s==4||s==5)&&o==0;ok(none==(Arrays.stream(c).sum()==0),"цена "+s+" "+o);}
  for(int i=0;i<20000;i++){Build b=Build.of(r.nextInt(4)|r.nextInt(4)<<4|r.nextInt(6)<<8|r.nextInt(4)<<12|r.nextInt(5)<<16|r.nextInt(4)<<20|r.nextInt(3)<<24|r.nextInt(5)<<28,0,1,2,3);ok(Arrays.stream(Price.cost(b,Price.own(b))).sum()==0,"своё даром");
   int[] have=r.ints(Price.KINDS,0,40).toArray(),cost=Price.cost(b,0),take=Price.bill(cost,have);if(take!=null)for(int k=0;k<Price.KINDS;k++)ok(take[k]>=0&&take[k]<=have[k],"забрал лишнее");boolean all=true;for(int k=0;k<Price.CHIP;k++)all&=have[k]>=cost[k];if(all)ok(take!=null&&Arrays.equals(take,cost),"хватает");}
  int[] chips=new int[Price.KINDS];chips[Price.CHIP]=3;ok(Price.bill(Price.level(2),chips)!=null&&Price.bill(Price.level(3),chips)==null,"старые чипы");
  System.out.printf("balance ok: дракон живёт %.1f-%.1f с (без предела %.1f), луч %.1f/с, лазер %.1f/с%n",least,most,raw,Build.of(0,0,0,0).gun(),Build.of(2,0,0,0).gun());parts();}}
