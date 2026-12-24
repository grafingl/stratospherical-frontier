package com.Apothic0n.StratosphericalExpansion.frontier.terrain;

import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import static java.lang.Math.*;

/** Independent legacy density sampler. Grid scale, climate and octave order:
 * https://github.com/OpenBetaGroup/beta-wiki/blob/main/worlds/generation/overworld.md */
public final class BetaNoise {
    public static final long MENU=2151901553968352745L;
    private static double lerp(double a,double b,double t){return a+(b-a)*t;}
    private static double fade(double t){return t*t*t*(t*(6*t-15)+10);}
    private static final class Layer {
        final double x,y,z;
        final int[] p=new int[512];
        Layer(Random rng){
            x=rng.nextDouble()*256;y=rng.nextDouble()*256;z=rng.nextDouble()*256;
            for(int i=0;i<256;i++)p[i]=i;
            for(int i=0;i<256;i++){
                int j=i+rng.nextInt(256-i),v=p[j];
                p[j]=p[i];p[i]=p[i+256]=v;
            }
        }
        double dot(int at,double a,double b,double c){
            int h=p[at]&15;
            double u=h<8?a:b,v=h<4?b:h==12||h==14?a:c;
            return ((h&1)==0?u:-u)+((h&2)==0?v:-v);
        }
        double plane(int left,int right,double a,double b,double c,double t){
            return lerp(dot(left,a,b,c),dot(right,a-1,b,c),t);
        }
        double sample(double a,double b,double c,double step){
            double vertical=b; a+=x;c+=z;b=step==0?0:b+y;
            int i=(int)floor(a)&255,j=(int)floor(b)&255,k=(int)floor(c)&255;
            a-=floor(a);b-=floor(b);c-=floor(c);
            // Legacy vertical interpolation reuses corner gradients until the next lattice cell.
            double g=step>0 && step<1?b-min(vertical,step*floor(b/step)):b;
            int l=p[i]+j,r=p[i+1]+j;
            int m=p[l]+k,n=p[r]+k,o=p[l+1]+k,q=p[r+1]+k;
            double t=fade(a),s=fade(b);
            return lerp(lerp(plane(m,n,a,g,c,t),plane(o,q,a,g-1,c,t),s),
                        lerp(plane(m+1,n+1,a,g,c-1,t),plane(o+1,q+1,a,g-1,c-1,t),s),fade(c));
        }
        double corner(int i,int j,double a,double b){
            double d=.5-a*a-b*b;
            if(d<=0)return 0;
            int g=p[(i&255)+p[j&255]]%12;
            double u=g<8?((g&1)==0?a:-a):0;
            double v=g>=4 && g<8?0:((g&(g>=8?1:2))==0?b:-b);
            return d*d*d*d*(u+v);
        }
        double simplex(double a,double b){
            a+=x;b+=y;
            double s=(a+b)*.3660254037844386;
            int i=(int)floor(a+s),j=(int)floor(b+s);
            double f=(i+j)*.21132486540518713;
            a+=f-i;b+=f-j;
            int u=a>b?1:0,v=1-u;
            return 70*(corner(i,j,a,b)+corner(i+u,j+v,a-u+.21132486540518713,b-v+.21132486540518713)
                    +corner(i+1,j+1,a-.5773502691896257,b-.5773502691896257));
        }
    }
    private static Layer[] layers(Random r,int size){
        var a=new Layer[size];
        for(int i=0;i<size;i++)a[i]=new Layer(r);
        return a;
    }
    private final Layer[] low,high,selector,land,depth,temp,humidity,variation;
    private final ConcurrentHashMap<Long,double[]> grid=new ConcurrentHashMap<>();
    public BetaNoise(long seed){
        var r=new Random(seed);
        low=layers(r,16);high=layers(r,16);selector=layers(r,8);
        layers(r,8);
        land=layers(r,10);depth=layers(r,16);
        temp=layers(new Random(seed*9871),4);humidity=layers(new Random(seed*39811),4);
        variation=layers(new Random(seed*543321),2);
    }
    private static double climate(Layer[] layers,int x,int z,double f,double ratio){
        double sum=0,amp=.55;
        for(var l:layers){sum+=amp*l.simplex(x*f,z*f);amp*=2;f*=ratio;}
        return sum;
    }
    private static double sum(Layer[] layers,int x,int y,int z,double scale,double dy){
        double s=0,w=1;
        for(var l:layers){s+=w*l.sample(x*scale/w,y*dy/w,z*scale/w,dy/w);w*=2;}
        return s;
    }
    private double[] grid(int x,int z,int cx,int cz){
        long id=(((long)cx)<<32)^(cz&0xffffffffL);
        return grid.computeIfAbsent(id,ignored->{
            double v=.5+1.1*climate(variation,cx,cz,.25/1.5,10./17);
            double t=.99*(.7+.15*climate(temp,cx,cz,.025f/1.5,.25))+.01*v;
            double wet=.998*(.5+.15*climate(humidity,cx,cz,.05f/1.5,1./3))+.002*v;
            double f=1-pow(1-clamp(wet,0,1)*clamp(1-(1-t)*(1-t),0,1),4);
            double d=sum(depth,x,0,z,200,0)/8000;
            d=3*max(d,-.3*d)-2;
            double strength=.5+(d<0?0:clamp((sum(land,x,0,z,1.121,0)+256)*f/512,0,1));
            double base=8.5+4.25*(d<0?max(-1,d/2)/2.8:min(d,1)/8);
            double[] column=new double[17];
            for(int y=0;y<=16;y++){
                double a=sum(low,x,y,z,684.412,684.412),b=sum(high,x,y,z,684.412,684.412);
                double blend=.5+sum(selector,x,y,z,684.412/80,684.412/160)/20;
                double n=lerp(a,b,clamp(blend,0,1))/512-(y-base)*(y<base?48:12)/strength;
                column[y]=y<=13?n:lerp(n,-10,(y-13)/3.);
            }
            return column;
        });
    }
    /** Returns the upper surface and the highest usable overhang in this column. */
    public record Relief(int top,int floor,int roof){}
    public Relief at(int x,int z) {
        int i=x>>2,j=z>>2,cx=(x&~15)+1+3*(i&3),cz=(z&~15)+1+3*(j&3);
        double[] a=grid(i,j,cx,cz),b=grid(i+1,j,cx+3,cz),c=grid(i,j+1,cx,cz+3),d=grid(i+1,j+1,cx+3,cz+3);
        double u=(x&3)*.25,v=(z&3)*.25,next=-10;
        int top=-1,roof=0;
        for(int row=15;row>=0;row--){
            double n=lerp(lerp(a[row],b[row],u),lerp(c[row],d[row],u),v);
            for(int off=7;off>=0;off--){
                int y=row*8+off;
                if(lerp(n,next,off*.125)>0){
                    if(top<0)top=y;
                    if(roof>0)return new Relief(top,y,roof);
                } else if(top>=0 && roof==0)roof=y+1;
            }
            if(top>=0 && row<6)break;
            next=n;
        }
        return new Relief(max(0,top),0,0);
    }
}
