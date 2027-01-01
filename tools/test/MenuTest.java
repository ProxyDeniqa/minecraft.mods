import com.proxydeniqa.mechforge.*;import com.proxydeniqa.mechforge.client.*;import java.util.*;
/** Тыкает меню ангара как игрок: кадр, мышь, клик, ответ сервера. Любое исключение = вылет в игре. bash tools/test/run.sh */
public class MenuTest{public static void main(String[] a){Random r=new Random(3);int raises=0,top=0;
 ForgeLayout.Paint p=new ForgeLayout.Paint(){public void fill(int x0,int y0,int x1,int y1,int c){}public void text(String s,int x,int y,int c){}public void item(int k,int x,int y,String n){if(k<0||k>=Price.KINDS)throw new AssertionError("материал");}public int width(String s){return s.length()*6;}public String word(String k){return k;}};
 int[][] sizes={{320,240},{427,240},{480,270},{640,355},{960,532},{1920,1066}};
 for(int run=0;run<600;run++){int[] z=sizes[run%6];ForgeLayout l=new ForgeLayout(z[0],z[1],Build.DEFAULT);l.free=run%2==0;int mx=0,my=0;
  for(int step=0;step<1500;step++){l.have=r.ints(Price.KINDS,0,40).toArray();if(step%50==0){l.owned=r.nextLong();l.trophies=l.owned&r.nextLong();}
   // порядок как в HangarScreen: hover по старым кнопкам, потом рисование
   l.hover(mx,my);l.below(p);l.shown();l.above(p,mx,my,"");
   if(r.nextInt(3)==0){mx=r.nextInt(z[0]);my=r.nextInt(z[1]);} // иначе мышь стоит на месте и жмёт снова
   int what=l.click(mx,my);if(what==ForgeLayout.RAISE){raises++;l.levels(l.build.raised(l.raised).levels());if(l.build.level(l.raised)==Build.TOP)top++;}}}
 System.out.println("menu ok: raises "+raises+", max level reached "+top);
 // точно случай из лога: мышь стоит на «+» мотора, жмём до пятого уровня и ещё
 for(int slot=0;slot<Build.SLOTS;slot++){if(slot==Build.EMPTY)continue;ForgeLayout l=new ForgeLayout(960,532,new Build(0,1,0,0,1,1,2,0,1,2,3));l.free=true;l.above(p,0,0,"");int x=-1,y=-1;for(int i=0;i<960&&x<0;i++)for(int j=0;j<532;j++){l.build=new Build(0,1,0,0,1,1,2,0,1,2,3);if(l.click(i,j)==ForgeLayout.RAISE&&l.raised==slot){x=i+3;y=j+3;break;}}
  l.build=new Build(0,1,0,0,1,1,2,0,1,2,3);for(int i=0;i<9;i++){l.hover(x,y);l.above(p,x,y,"");if(l.click(x,y)==ForgeLayout.RAISE)l.levels(l.build.raised(slot).levels());}if(l.build.level(slot)!=5)throw new AssertionError("slot "+slot);}
 System.out.println("max each slot ok");}}
