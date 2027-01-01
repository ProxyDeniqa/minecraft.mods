package com.proxydeniqa.kairos.client;
/** progress open cannon ring wound */
public class KDump{public static void main(String[] a){StringBuilder o=new StringBuilder();SuitGeometry.Look k=new SuitGeometry.Look();float[] v=new float[5];v[0]=1;for(int i=0;i<a.length;i++)v[i]=Float.parseFloat(a[i]);
 k.progress=v[0];k.open=v[1];k.cannon=v[2];k.ring=v[3];k.spin=v[3]*.8f;if(v[4]>0)k.wounds=new float[][]{{1,1,4,-3,v[4]}};int[] n={0};
 for(SuitGeometry.Part t:SuitGeometry.Part.values()){boolean l=t==SuitGeometry.Part.RIGHT_LEG||t==SuitGeometry.Part.LEFT_LEG;
 SuitGeometry.build(t,t==SuitGeometry.Part.HEAD?.6f:l?.28f:t==SuitGeometry.Part.BODY?.38f:.3f,k,(x,u,nx,ny,nz,sh,gl)->{n[0]++;for(int i=0;i<4;i++){o.append(x[i*3]+t.px).append(' ').append(x[i*3+1]+t.py).append(' ').append(x[i*3+2]+t.pz).append(' ');}for(float q:u)o.append(q).append(' ');o.append(nx+" "+ny+" "+nz+" "+sh+" "+gl+"\n");});}
 System.err.println("quads "+n[0]);System.out.print(o);}}
