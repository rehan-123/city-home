package com.rehan.cityhome;
/** What the album cover lends to the screen: its colour, and a version of itself that melts into the map. */
public final class Tint {
  private static float sm(float a,float b,float x){float k=Math.max(0,Math.min(1,(x-a)/(b-a)));return k*k*(3-2*k);}
  /** The cover's liveliest colour, evened out so that it always glows and never glares. 0 when the cover is close to grey. */
  static int glow(int[] px){float[] w=new float[24],r=new float[24],g=new float[24],b=new float[24];for(int c:px){float R=(c>>16&255)/255f,G=(c>>8&255)/255f,B=(c&255)/255f,hi=Math.max(R,Math.max(G,B)),lo=Math.min(R,Math.min(G,B)),s=hi-lo;if(s<.12f||hi<.18f)continue;float h=hi==R?(G-B)/s:hi==G?2+(B-R)/s:4+(R-G)/s;int i=(int)Math.floor(((h/6)+1)%1*24)%24;float q=s*s*hi;w[i]+=q;r[i]+=R*q;g[i]+=G*q;b[i]+=B*q;}
    int o=0;float best=0,all=0;for(int i=0;i<24;i++){float q=w[i]+.6f*(w[(i+1)%24]+w[(i+23)%24]);all+=w[i];if(q>best){best=q;o=i;}}if(all<px.length*.004f)return 0;
    float R=r[o]/w[o],G=g[o]/w[o],B=b[o]/w[o],hi=Math.max(R,Math.max(G,B)),k=.62f/hi;return 0xff000000|Math.round(Math.min(1,R*k)*255)<<16|Math.round(Math.min(1,G*k)*255)<<8|Math.round(Math.min(1,B*k)*255);}
  /** Fades a square cover out to the left and below, and shades its top a little for the buttons there. Changes px. */
  static void melt(int[] px,int n){for(int y=0;y<n;y++){float v=(y+.5f)/n,d=1-sm(.50f,.97f,v),top=.62f+.38f*sm(0,.24f,v),low=1-.35f*sm(.45f,.8f,v);for(int x=0;x<n;x++){float u=(x+.5f)/n,a=d*sm(0,.40f,u),k=top*low;int c=px[y*n+x];px[y*n+x]=Math.round(255*a)<<24|Math.round((c>>16&255)*k)<<16|Math.round((c>>8&255)*k)<<8|Math.round((c&255)*k);}}}
  /** The showroom lit in the song's colours: room is the plain picture, cover the blurred cover stretched to the same size. The brightness stays the room's own. */
  static void room(int[] room,int[] cover){for(int i=0;i<room.length;i++){int a=room[i],c=cover[i];float l=((a>>16&255)*.30f+(a>>8&255)*.59f+(a&255)*.11f),r=c>>16&255,g=c>>8&255,b=c&255,m=Math.max(24,Math.max(r,Math.max(g,b))),k=1.18f*l;
      int R=Math.min(255,Math.round(k*(.30f+.78f*r/m))),G=Math.min(255,Math.round(k*(.30f+.78f*g/m))),B=Math.min(255,Math.round(k*(.30f+.78f*b/m)));room[i]=0xff000000|R<<16|G<<8|B;}}
}
