package com.proxydeniqa.dragonphone.client;
/** args: air flap power yaw pitch jaw bank dive climb step stride charge beam coil squash rest doze spread paw blink hatch drop kick twitch lash */
public class NDump{public static void main(String[] a){float[] v=new float[25];for(int i=0;i<a.length;i++)v[i]=Float.parseFloat(a[i]);StringBuilder o=new StringBuilder();
 CyberGeometry.build(new DragonPose(10,v[0],v[1],v[2],v[3],v[4],v[5],v[6],v[7],v[8],v[9],v[10],v[11],v[12],v[13],v[14],v[15],v[16],v[17],v[18],v[19],v[20],v[21],v[22],v[23],v[24]),(x,u,nx,ny,nz,sh,gl)->{for(float f:x)o.append(f).append(' ');for(float f:u)o.append(f).append(' ');o.append(nx+" "+ny+" "+nz+" "+sh+" "+gl+"\n");});System.out.print(o);}}
