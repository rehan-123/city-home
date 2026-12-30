package com.rehan.cityhome;
/** Minimal SVG path reader that feeds any drawing back end. */
public final class Svg {
  public interface Pen { void m(float x,float y); void l(float x,float y); void c(float a,float b,float c,float d,float x,float y); void z(); }
  private final String s; private int i;
  private Svg(String s){this.s=s;}
  private void ws(){while(i<s.length()&&(s.charAt(i)==' '||s.charAt(i)==','))i++;}
  private boolean num(){ws();if(i>=s.length())return false;char c=s.charAt(i);return c=='-'||c=='.'||(c>='0'&&c<='9');}
  private float n(){ws();int b=i;boolean dot=false;if(s.charAt(i)=='-')i++;
    while(i<s.length()){char c=s.charAt(i);if(c=='.'){if(dot)break;dot=true;}else if((c=='E'||c=='e')&&i+1<s.length()&&(s.charAt(i+1)=='-'||Character.isDigit(s.charAt(i+1)))){i++;}else if(c<'0'||c>'9')break;i++;}
    return Float.parseFloat(s.substring(b,i));}
  private float flag(){ws();return s.charAt(i++)-'0';}
  public static void draw(String d,Pen p){new Svg(d).run(p);}
  private void run(Pen p){
    float x=0,y=0,sx=0,sy=0;char cmd='M';
    while(true){ws();if(i>=s.length())return;
      if(!num())cmd=s.charAt(i++);
      boolean r=Character.isLowerCase(cmd);float ox=r?x:0,oy=r?y:0;
      switch(Character.toUpperCase(cmd)){
        case 'M':x=ox+n();y=oy+n();sx=x;sy=y;p.m(x,y);cmd=r?'l':'L';break;
        case 'L':x=ox+n();y=oy+n();p.l(x,y);break;
        case 'H':x=ox+n();p.l(x,y);break;
        case 'V':y=oy+n();p.l(x,y);break;
        case 'C':{float a=ox+n(),b=oy+n(),c=ox+n(),e=oy+n();x=ox+n();y=oy+n();p.c(a,b,c,e,x,y);break;}
        case 'Q':{float a=ox+n(),b=oy+n(),nx=ox+n(),ny=oy+n();
          p.c(x+(a-x)*2/3,y+(b-y)*2/3,nx+(a-nx)*2/3,ny+(b-ny)*2/3,nx,ny);x=nx;y=ny;break;}
        case 'A':{float rx=n(),ry=n();n();float la=flag(),sw=flag(),nx=ox+n(),ny=oy+n();arc(p,x,y,rx,ry,la>0,sw>0,nx,ny);x=nx;y=ny;break;}
        case 'Z':p.z();x=sx;y=sy;break;
        default:throw new IllegalArgumentException("path "+cmd);
      }}}
  private static void arc(Pen p,double x1,double y1,double rx,double ry,boolean la,boolean sw,double x2,double y2){
    double dx=(x1-x2)/2,dy=(y1-y2)/2,l=dx*dx/(rx*rx)+dy*dy/(ry*ry);if(l>1){rx*=Math.sqrt(l);ry*=Math.sqrt(l);}
    double num=rx*rx*ry*ry-rx*rx*dy*dy-ry*ry*dx*dx,den=rx*rx*dy*dy+ry*ry*dx*dx;
    double k=den==0?0:Math.sqrt(Math.max(0,num/den))*(la==sw?-1:1);
    double cx_=k*rx*dy/ry,cy_=-k*ry*dx/rx,cx=cx_+(x1+x2)/2,cy=cy_+(y1+y2)/2;
    double a=Math.atan2((dy-cy_)/ry,(dx-cx_)/rx),b=Math.atan2((-dy-cy_)/ry,(-dx-cx_)/rx),d=b-a;
    if(sw&&d<0)d+=2*Math.PI;if(!sw&&d>0)d-=2*Math.PI;
    int seg=(int)Math.ceil(Math.abs(d)/(Math.PI/2)-1e-6);if(seg<1)return;d/=seg;double t=4.0/3*Math.tan(d/4);
    for(int q=0;q<seg;q++){double e=a+d;double ca=Math.cos(a),sa=Math.sin(a),ce=Math.cos(e),se=Math.sin(e);
      p.c((float)(cx+rx*(ca-t*sa)),(float)(cy+ry*(sa+t*ca)),(float)(cx+rx*(ce+t*se)),(float)(cy+ry*(se-t*ce)),(float)(cx+rx*ce),(float)(cy+ry*se));a=e;}
  }
}
