import com.proxydeniqa.deepwell.land.*;import java.awt.image.*;import java.io.*;
/** Карта слоя 2 и проверка «не пусто»: javac -d /tmp/m map2.java land/{Edge,Toll,TollSites}.java && java -cp /tmp/m map2 -> /tmp/map2.png */
public class map2{public static void main(String[] a)throws Exception{int S=1100;var im=new BufferedImage(S,S,1);double w=0,hi=0;int n=0,MX=Toll.MID_X,MZ=Toll.MID_Z;
 for(int i=0;i<S;i++)for(int j=0;j<S;j++){int lx=(i-S/2)*2,lz=(j-S/2)*2,x=lx+MX,z=lz+MZ;double g=Toll.ground(x,z),e=Toll.ground(x-2,z-2);int c;double sh=1+Math.max(-.5,Math.min(.5,(g-e)*.12));
  if(Math.hypot(lx,lz)<850){n++;if(g<96)w++;hi=Math.max(hi,g);}
  if(g<96)c=0x5a5563;else if(g<=98)c=0xe0ccc8;else{int v=(int)(60+(g-96)*1.1);c=Math.min(255,v)<<16|Math.min(255,v-4)<<8|Math.min(255,v-4);if(Toll.woods(x,z)>.15)c=0xa86a68;}
  int r=(int)Math.min(255,(c>>16&255)*sh),q=(int)Math.min(255,(c>>8&255)*sh),b=(int)Math.min(255,(c&255)*sh);if(Toll.gap(x,z)<0){r=(r+255)/2;q=(q+240)/2;}
  if(Math.hypot(lx-Toll.POST_X,lz-Toll.POST_Z)<25){r=200;q=40;b=40;}if(Math.hypot(lx-Toll.VIEW_X,lz-Toll.VIEW_Z)<6){r=20;q=255;b=60;}if(Math.hypot(lx-Toll.FALL_X,lz-Toll.FALL_Z)<6){r=20;q=60;b=255;}
  for(double[] k:Toll.BELLS)if(Math.abs(Math.hypot(lx-k[0],lz-k[1])-k[3])<2){r=255;q=220;b=40;}im.setRGB(i,j,r<<16|q<<8|b);}
 int[] C={0xff8800,0xffffff,0xff00ff,0xff0000,0x0000ff,0x552200,0x00ffff,0x00ff00,0x003300};int[] k=new int[9];
 for(var s:TollSites.near(MX-1000,MZ-1000,MX+1000,MZ+1000,0)){int d=(int)Math.hypot(s.x()-MX,s.z()-MZ);if(k[s.kind().ordinal()]++<40&&d<420)System.out.println(s.kind()+" "+s.x()+" "+s.y()+" "+s.z());for(int p=-2;p<=2;p++)for(int q=-2;q<=2;q++)im.setRGB((s.x()-MX)/2+S/2+p,(s.z()-MZ)/2+S/2+q,C[s.kind().ordinal()]);}
 javax.imageio.ImageIO.write(im,"png",new File("/tmp/map2.png"));System.out.println("water "+w/n+" highest "+hi+" kinds "+java.util.Arrays.toString(k)+" post "+(Toll.POST_X+MX)+" "+(Toll.POST_Z+MZ)+" fall "+(Toll.FALL_X+MX)+" "+(Toll.FALL_Z+MZ)+" view "+(Toll.VIEW_X+MX)+" "+(Toll.VIEW_Z+MZ));
 var R=new java.util.Random(1);int bad=0,min=99,T=3000;double sum=0;for(int t=0;t<T;t++){double an=R.nextDouble()*7,x=R.nextDouble()*1000-500+MX,z=R.nextDouble()*1000-500+MZ,X=x+Math.cos(an)*300,Z=z+Math.sin(an)*300;int c=0;
  for(var s:TollSites.near((int)Math.min(x,X),(int)Math.min(z,Z),(int)Math.max(x,X),(int)Math.max(z,Z),50)){double u=Math.max(0,Math.min(300,(s.x()-x)*Math.cos(an)+(s.z()-z)*Math.sin(an)));if(Math.hypot(s.x()-x-Math.cos(an)*u,s.z()-z-Math.sin(an)*u)<50)c++;}
  sum+=c;if(c<3)bad++;min=Math.min(min,c);}System.out.println("walk 300: mean "+sum/T+" min "+min+" below3 "+100.*bad/T+"%");
}}
