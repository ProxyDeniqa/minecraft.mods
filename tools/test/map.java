import com.proxydeniqa.deepwell.land.*;import java.awt.image.*;import java.io.*;
public class map{public static void main(String[] a)throws Exception{int S=1100;var im=new BufferedImage(S,S,1);double w=0;int n=0;
 for(int i=0;i<S;i++)for(int j=0;j<S;j++){int x=(i-S/2)*2,z=(j-S/2)*2;double g=Edge.ground(x,z),e=Edge.ground(x-2,z-2);int c;double sh=1+Math.max(-.45,Math.min(.45,(g-e)*.12));
  if(Math.hypot(x,z)<900){n++;if(g<96)w++;}
  if(g<96&&g>15)c=0x6b9c96;else if(g<=97)c=0xd8c49a;else{int v=(int)(110+(g-96)*1.0);c=Math.min(255,v)<<16|Math.min(255,v+14)<<8|Math.min(255,v-10);if(Edge.woods(x,z)>.15)c=0x6f8160;}
  if(g<20)c=0x201010;
  int r=(int)Math.min(255,(c>>16&255)*sh),q=(int)Math.min(255,(c>>8&255)*sh),b=(int)Math.min(255,(c&255)*sh);double gp=Edge.gap(x,z);if(gp<0){r=(r+255)/2;q=(q+240)/2;}
  if(Math.hypot(x-Edge.POST_X,z-Edge.POST_Z)<20){r=200;q=40;b=40;}if(Math.hypot(x-Edge.FALL_X,z-Edge.FALL_Z)<6){r=20;q=60;b=255;}im.setRGB(i,j,r<<16|q<<8|b);}
 int[] C={0xff8800,0xffffff,0xff00ff,0xff0000,0x0000ff,0x552200,0x00ffff,0x003300};int[] k=new int[8];
 for(var s:Sites.near(-1000,-1000,1000,1000,0)){k[s.kind().ordinal()]++;for(int p=-2;p<=2;p++)for(int q=-2;q<=2;q++)im.setRGB(s.x()/2+S/2+p,s.z()/2+S/2+q,C[s.kind().ordinal()]);}
 javax.imageio.ImageIO.write(im,"png",new File("/tmp/map.png"));System.out.println("water "+w/n+" kinds "+java.util.Arrays.toString(k)+" post "+Edge.POST_X+" "+Edge.POST_Z+" fall "+Edge.FALL_X+" "+Edge.FALL_Z);
 // проверка «не пусто»: 300 блоков в любую сторону
 var R=new java.util.Random(1);int bad=0,min=99,T=3000;double sum=0;for(int t=0;t<T;t++){double an=R.nextDouble()*7,x=R.nextDouble()*1000-500,z=R.nextDouble()*1000-500,X=x+Math.cos(an)*300,Z=z+Math.sin(an)*300;int c=0;
  for(var s:Sites.near((int)Math.min(x,X),(int)Math.min(z,Z),(int)Math.max(x,X),(int)Math.max(z,Z),50)){double u=Math.max(0,Math.min(300,(s.x()-x)*Math.cos(an)+(s.z()-z)*Math.sin(an)));if(Math.hypot(s.x()-x-Math.cos(an)*u,s.z()-z-Math.sin(an)*u)<50)c++;}
  sum+=c;if(c<3)bad++;min=Math.min(min,c);}System.out.println("walk 300: mean "+sum/T+" min "+min+" below3 "+100.*bad/T+"%");
}}
