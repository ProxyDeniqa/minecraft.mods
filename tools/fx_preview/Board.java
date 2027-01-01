import com.proxydeniqa.dragonphone.*;
/** Preview of getting inside: frames 0..165, then the view from the cabin. */
public class Board extends Trailer{
 static double p;static void setup(){Trailer.setup();END=9;STAGE=new Board();motion.rest=0;warm(60);}
 static double at(double t){return Math.max(0,Math.min(1,(t-.5)*20*Boarding.IN));}
 @Override public void step(int n){double t=n/20.0;ATO=AT.clone();base();if(t>4){motion.air=true;if(t<4.06){AT[1]=G+22;ATO=AT.clone();warm(60);}motion.speed=1.2;}
  motion.hatchWas=motion.hatch;motion.dropWas=motion.drop;motion.hatch=Boarding.hatch((float)at(t));motion.drop=Boarding.drop((float)at(t));motion.tick();fx.tick(Film::solidAt,beams);}
 @Override public double[][] camera(double t){INSIDE=t>4;if(!INSIDE)return new double[][]{{-2.6,G+1.25,3.4},{0,G+1.75,-5},{56}};
  double k=(t-4)/5;double[] c={AT[0],AT[1]+3.72,AT[2]+.8};double yaw=k<.5?0:-1.0;return new double[][]{c,{c[0]+Math.sin(yaw)*9,c[1]-1.2,c[2]+Math.cos(yaw)*9},{75}};}
 @Override public void extra(float q){if(INSIDE)return;float b=(float)at(now2(q));if(b>=Boarding.INSIDE)return;double f=b<Boarding.GROUND?1.5:1.5+(13-1.5)*(1-Boarding.drop(b)),k=K,y=G+f*k,z=AT[2]+5*k,x=0;double wk=Boarding.walk(b);boolean sit=wk>.98;x+=(1-wk)*-4;z+=(1-wk)*2;y=sit?y:G;
  if(sit){bx(x-.13,y+.62,z+.3,.23,.25,.75,.4f,.35f,.8f);bx(x+.13,y+.62,z+.3,.23,.25,.75,.4f,.35f,.8f);y-=.1;}else{bx(x-.12,y+.37,z,.23,.75,.25,.4f,.35f,.8f);bx(x+.13,y+.37,z,.23,.75,.25,.4f,.35f,.8f);}
  bx(x,y+1.12,z,.5,.75,.27,.9f,.4f,.85f);bx(x,y+1.75,z,.5,.5,.5,1.5f,1.1f,.95f);bx(x-.37,y+1.15,z,.22,.7,.25,1.5f,1.1f,.95f);bx(x+.37,y+1.15,z,.22,.7,.25,1.5f,1.1f,.95f);}
 static double now2(float q){return F/30.0;}static int F=0;
}
