package com.proxydeniqa.seraphwings.client;
public class RDump{public static void main(String[] a){StringBuilder o=new StringBuilder();float g=Float.parseFloat(a[1]),t=Float.parseFloat(a[2]);int r=Integer.parseInt(a[3]);boolean d=a[0].equals("devil");
 float[] of={0,0};WingBuilder.Sink k=(x,u,nx,ny,nz,sh,gl)->{for(int i=0;i<4;i++)o.append(x[i*3]+of[0]).append(' ').append(x[i*3+1]+of[1]).append(' ').append(x[i*3+2]).append(' ');for(float f:u)o.append(f).append(' ');o.append(nx+" "+ny+" "+nz+" "+sh+" "+gl+"\n");};
 if(d){RaceGeometry.horns(g,r,k);RaceGeometry.tail(g,t,0.3f,k);}else RaceGeometry.halo(g,t,r,k);
 for(int s=-1;s<=1;s+=2){of[0]=5*s;of[1]=2;RaceGeometry.arm(d,s,g,t,r,k);if(!d&&r>=3){of[0]=1.9f*s;of[1]=12;RaceGeometry.leg(g,t,s,k);}}
 System.out.print(o);}}
