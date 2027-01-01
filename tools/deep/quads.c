// Рисует текстурные четырёхугольники: перспектива, тень от солнца, дымка. gcc -O3 -march=native -ffast-math -shared -fPIC
#include <math.h>
#include <stdlib.h>
#include <string.h>
typedef struct{float p[12],uv[8],sh[4],n[3];int t;}Q;
static float dot(const float*a,const float*b){return a[0]*b[0]+a[1]*b[1]+a[2]*b[2];}
#define SM 3072
void draw(const Q*q,int n,const unsigned char*tex,const float*eye,const float*R,const float*U,const float*F,float foc,
 int W,int H,const float*sun,const float*c,float rad,const float*lit,const float*amb,const float*fog,float f0,float f1,unsigned char*out,unsigned char*glow){
 float*z=malloc(W*H*4),*s=malloc(SM*SM*4);for(int i=0;i<W*H;i++)z[i]=1e-9;for(int i=0;i<SM*SM;i++)s[i]=1e9;
 float a[3]={-sun[2],0,sun[0]},l=sqrtf(dot(a,a));for(int i=0;i<3;i++)a[i]/=l;
 float b[3]={sun[1]*a[2]-sun[2]*a[1],sun[2]*a[0]-sun[0]*a[2],sun[0]*a[1]-sun[1]*a[0]};
 for(int pass=0;pass<2;pass++){int w=pass?W:SM,h=pass?H:SM;
 for(int i=0;i<n;i++){float X[4],Y[4],Z[4],sx[4],sy[4],sd[4];int bad=0;
  for(int k=0;k<4;k++){float d[3];for(int j=0;j<3;j++)d[j]=q[i].p[k*3+j]-c[j];
   sx[k]=(dot(d,a)/rad*.5f+.5f)*SM;sy[k]=(dot(d,b)/rad*.5f+.5f)*SM;sd[k]=-dot(d,sun);
   if(pass){for(int j=0;j<3;j++)d[j]=q[i].p[k*3+j]-eye[j];float v=dot(d,F);if(v<.2f)bad=1;Z[k]=1/v;X[k]=W*.5f+dot(d,R)*foc/v;Y[k]=H*.5f-dot(d,U)*foc/v;}
   else{X[k]=sx[k];Y[k]=sy[k];Z[k]=1;}}
  if(bad)continue;
  float nl=dot(q[i].n,sun);
  for(int t=0;t<2;t++){int A=0,B=t+1,C=t+2;float ar=(X[B]-X[A])*(Y[C]-Y[A])-(X[C]-X[A])*(Y[B]-Y[A]);if(fabsf(ar)<1e-6)continue;
   int x0=fmaxf(0,floorf(fminf(X[A],fminf(X[B],X[C])))),x1=fminf(w-1,ceilf(fmaxf(X[A],fmaxf(X[B],X[C]))));
   int y0=fmaxf(0,floorf(fminf(Y[A],fminf(Y[B],Y[C])))),y1=fminf(h-1,ceilf(fmaxf(Y[A],fmaxf(Y[B],Y[C]))));
   for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){float px=x+.5f,py=y+.5f;
    float wb=((px-X[A])*(Y[C]-Y[A])-(X[C]-X[A])*(py-Y[A]))/ar,wc=((X[B]-X[A])*(py-Y[A])-(px-X[A])*(Y[B]-Y[A]))/ar,wa=1-wb-wc;
    if(wa<-1e-5||wb<-1e-5||wc<-1e-5)continue;
    float iz=wa*Z[A]+wb*Z[B]+wc*Z[C];int o=y*w+x;if(pass&&iz<=z[o])continue;
    float ka=wa*Z[A]/iz,kb=wb*Z[B]/iz,kc=wc*Z[C]/iz;
#define I(v,m,f) (ka*v[A*m+f]+kb*v[B*m+f]+kc*v[C*m+f])
    float dep=I(sd,1,0);if(!pass&&dep>=s[o])continue;
    int tu=I(q[i].uv,2,0),tv=I(q[i].uv,2,1);tu=tu<0?0:tu>15?15:tu;tv=tv<0?0:tv>15?15:tv;
    const unsigned char*T=tex+((q[i].t*16+tv)*16+tu)*5;if(T[3]<128)continue;
    if(!pass){s[o]=dep;continue;}
    z[o]=iz;float S=0;
    if(nl>0){float u=I(sx,1,0),v=I(sy,1,0);for(int e=-1;e<2;e++)for(int f=-1;f<2;f++){int g=u+e*1.4f,r=v+f*1.4f;S+=(g<0||r<0||g>=SM||r>=SM||s[r*SM+g]>dep-rad*.0012f-.05f);}S/=9;}
    float sh=I(q[i].sh,1,0),fg=(1/iz-f0)/(f1-f0);fg=fg<0?0:fg>1?1:fg;
    for(int k=0;k<3;k++){float L=(amb[k]+lit[k]*S*nl)*sh*(q[i].n[1]>.5f?1:q[i].n[1]<-.5f?.62f:fabsf(q[i].n[0])>.5f?.8f:.9f);if(T[4])L=1.15f;
     float v=T[k]*L;v=v*(1-fg)+fog[k]*fg;out[o*4+k]=v>255?255:v;glow[o*3+k]=T[4]?T[k]*(1-fg):0;}out[o*4+3]=255;}}}}
 free(z);free(s);}
