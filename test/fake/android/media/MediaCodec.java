package android.media;
import java.nio.ByteBuffer;import java.util.*;
/** A pretend hardware decoder: needs some pictures in hand before it answers, takes time, and refuses a second user on the same surface. */
public class MediaCodec{public static final int BUFFER_FLAG_KEY_FRAME=1;public static class BufferInfo{public long presentationTimeUs;public int size=4,flags;}
  public static int depth=2;public static boolean broken=false,stall=false;public static List<long[]> glass=Collections.synchronizedList(new ArrayList<long[]>());public static List<String> wrong=Collections.synchronizedList(new ArrayList<String>());static int users=0;
  ByteBuffer[] in=new ByteBuffer[6];Deque<Integer> free=new ArrayDeque<Integer>();Deque<long[]> q=new ArrayDeque<long[]>();Map<Integer,long[]> held=new HashMap<Integer,long[]>();int outs=0,prev=-1;boolean on;
  public static MediaCodec createDecoderByType(String t)throws java.io.IOException{if(broken)throw new java.io.IOException("no decoder");return new MediaCodec();}
  public void configure(MediaFormat f,android.view.Surface s,Object c,int g){synchronized(MediaCodec.class){if(users++>0)wrong.add("two players on one surface");}on=true;for(int i=0;i<6;i++){in[i]=ByteBuffer.allocate(64);free.add(i);}}
  public void start(){}public void stop(){}public void release(){if(on)synchronized(MediaCodec.class){users--;}on=false;}public String getName(){return "fake";}
  public int dequeueInputBuffer(long t){Integer i=free.poll();return i==null?-1:i;}public ByteBuffer getInputBuffer(int i){return in[i];}
  public void queueInputBuffer(int i,int o,int n,long pts,int fl){ByteBuffer b=in[i];b.position(0);int id=b.getInt();free.add(i);if(n!=4+id%3)wrong.add("size of "+id);boolean key=false;for(int k:new int[]{0,60,150,170,210,230,260})key|=k==id;if(!key&&id!=prev+1)wrong.add("picture "+id+" fed after "+prev);prev=id;q.add(new long[]{id,pts});}
  public int dequeueOutputBuffer(BufferInfo b,long us){if(!stall&&q.size()>depth&&held.size()<4){long[] x=q.poll();b.presentationTimeUs=x[1];held.put(++outs,x);return outs;}try{Thread.sleep(us/1000);}catch(InterruptedException e){Thread.currentThread().interrupt();}return -1;}
  public void releaseOutputBuffer(int i,boolean show){long[] x=held.remove(i);if(x==null)wrong.add("released twice");else if(show)glass.add(new long[]{x[0],System.nanoTime()/1000000});}}
