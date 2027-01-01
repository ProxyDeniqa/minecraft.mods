package com.proxydeniqa.seraphwings.client;
public class Dump{public static void main(String[] a){StringBuilder o=new StringBuilder();float[] v=new float[7];for(int i=1;i<a.length;i++)v[i-1]=Float.parseFloat(a[i]);
 float g=v[5],h=v[6];if(g>=10)g=WingPose.gust(g-10);if(h>=10)h=WingPose.heave(h-10);
 WingPose p=WingPose.of(v[0],v[1],v[2],0,v[3],v[4],g,h);
 WingBuilder.Sink k=(x,u,nx,ny,nz,sh,gl)->{for(float f:x)o.append(f).append(' ');for(float f:u)o.append(f).append(' ');o.append(nx+" "+ny+" "+nz+" "+sh+" "+gl+"\n");};
 for(int s=-1;s<=1;s+=2)if(a[0].equals("devil"))DevilWingGeometry.build(s,p,k);else AngelWingGeometry.build(s,p,k);
 System.out.print(o);}}
