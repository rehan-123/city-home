package com.rehan.cityhome;
import java.io.*;
import java.math.BigInteger;
import java.net.*;
import java.security.*;
import java.security.interfaces.*;
import java.security.spec.*;
import java.util.*;
import javax.crypto.Cipher;
/**
 * A very small ADB client that only ever talks to this stereo itself, at 127.0.0.1. It gives the set-up page the same limited rights the Mac
 * script has, without a Mac: the "shell" user, not root. The first time, Android asks the driver to allow it. No Android classes, so it can be
 * tested against a real ADB off the car.
 */
final class Adb implements Closeable {
  static final int CNXN=0x4e584e43,AUTH=0x48545541,OPEN=0x4e45504f,OKAY=0x59414b4f,CLSE=0x45534c43,WRTE=0x45545257,VERSION=0x01000000,MAX=4096;
  /** Told once if the stereo is showing its "Allow USB debugging?" question. */
  interface Wait{void asking();}
  static final class No extends IOException{No(String s){super(s);}}
  private final Socket s;private final DataInputStream in;private final OutputStream out;private int next=1;String banner="";
  private int cmd,a0,a1;private byte[] body;

  Adb(int port,KeyPair key,int waitMs,Wait w)throws IOException{
    s=new Socket();try{s.connect(new InetSocketAddress(InetAddress.getByAddress(new byte[]{127,0,0,1}),port),3000);s.setTcpNoDelay(true);in=new DataInputStream(new BufferedInputStream(s.getInputStream()));out=s.getOutputStream();
      s.setSoTimeout(8000);send(CNXN,VERSION,MAX,"host::\0".getBytes("UTF-8"));boolean signed=false,asked=false;
      while(true){try{read();}catch(SocketTimeoutException e){throw new No(asked?"not allowed":"no answer");}
        if(cmd==CNXN){banner=new String(body,"UTF-8");break;}
        if(cmd!=AUTH||a0!=1)throw new No("unexpected answer");
        if(!signed){signed=true;send(AUTH,2,0,sign((RSAPrivateKey)key.getPrivate(),body));}
        else if(!asked){asked=true;if(w!=null)w.asking();s.setSoTimeout(waitMs);send(AUTH,3,0,(pub((RSAPublicKey)key.getPublic())+" cityhome@stereo\0").getBytes("UTF-8"));}
        else throw new No("not allowed");}
    }catch(IOException e){close();throw e;}catch(GeneralSecurityException e){close();throw new No("key: "+e.getMessage());}}

  /** Runs one command as the shell user and returns everything it printed. */
  String sh(String c,int ms)throws IOException{int id=next++,far=0;s.setSoTimeout(ms);ByteArrayOutputStream o=new ByteArrayOutputStream();send(OPEN,id,0,("shell:"+c+"\0").getBytes("UTF-8"));
    while(true){read();if(a1!=id)continue;
      if(cmd==OKAY)far=a0;else if(cmd==WRTE){far=a0;if(o.size()<400000)o.write(body);send(OKAY,id,far,null);}
      else if(cmd==CLSE){if(far==0)throw new No("refused");send(CLSE,id,far,null);return new String(o.toByteArray(),"UTF-8").replace("\r","");}}}
  @Override public void close(){try{s.close();}catch(IOException e){}}

  private void send(int c,int x,int y,byte[] d)throws IOException{int n=d==null?0:d.length,sum=0;byte[] p=new byte[24+n];for(int i=0;i<n;i++){sum+=d[i]&255;p[24+i]=d[i];}int[] h={c,x,y,n,sum,~c};for(int i=0;i<6;i++)le(p,i*4,h[i]);out.write(p);out.flush();}
  private void read()throws IOException{byte[] h=new byte[24];in.readFully(h);cmd=le(h,0);a0=le(h,4);a1=le(h,8);int n=le(h,12);if(le(h,20)!=~cmd||n<0||n>1<<20)throw new No("not adb");body=new byte[n];in.readFully(body);}
  private static void le(byte[] b,int o,int v){for(int i=0;i<4;i++)b[o+i]=(byte)(v>>>8*i);}
  private static int le(byte[] b,int o){return (b[o]&255)|(b[o+1]&255)<<8|(b[o+2]&255)<<16|(b[o+3]&255)<<24;}

  // ---- the key that says "City Home" to the stereo ----
  private static final byte[] SHA1={0x30,0x21,0x30,0x09,0x06,0x05,0x2b,0x0e,0x03,0x02,0x1a,0x05,0x00,0x04,0x14};
  /** The padding is written out here, because phones and stereos differ in how they add it for a private key. */
  static byte[] sign(RSAPrivateKey k,byte[] token)throws GeneralSecurityException{byte[] d=new byte[256];Arrays.fill(d,(byte)255);d[0]=0;d[1]=1;int o=256-token.length-SHA1.length;d[o-1]=0;System.arraycopy(SHA1,0,d,o,SHA1.length);System.arraycopy(token,0,d,256-token.length,token.length);Cipher c=Cipher.getInstance("RSA/ECB/NoPadding");c.init(Cipher.ENCRYPT_MODE,k);return c.doFinal(d);}
  /** Android's own public key layout: size, a Montgomery constant, the modulus, R squared and the exponent, all little-endian. */
  static String pub(RSAPublicKey k){BigInteger n=k.getModulus(),b32=BigInteger.ONE.shiftLeft(32),rr=BigInteger.ONE.shiftLeft(4096).mod(n);byte[] o=new byte[524];le(o,0,64);le(o,4,b32.subtract(n.modInverse(b32)).intValue());for(int i=0;i<64;i++){le(o,8+i*4,n.shiftRight(32*i).intValue());le(o,264+i*4,rr.shiftRight(32*i).intValue());}le(o,520,k.getPublicExponent().intValue());return b64(o);}
  private static final String B="ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
  static String b64(byte[] d){StringBuilder s=new StringBuilder();for(int i=0;i<d.length;i+=3){int n=d.length-i,v=(d[i]&255)<<16|(n>1?(d[i+1]&255)<<8:0)|(n>2?d[i+2]&255:0);s.append(B.charAt(v>>18)).append(B.charAt(v>>12&63)).append(n>1?B.charAt(v>>6&63):'=').append(n>2?B.charAt(v&63):'=');}return s.toString();}
  /** One key for this stereo, made once and kept in City Home's private storage, so Android only has to ask once. */
  static KeyPair key(File f)throws IOException,GeneralSecurityException{KeyFactory q=KeyFactory.getInstance("RSA");
    if(f.length()>600)try{DataInputStream i=new DataInputStream(new FileInputStream(f));byte[] b=new byte[(int)f.length()];i.readFully(b);i.close();RSAPrivateCrtKey p=(RSAPrivateCrtKey)q.generatePrivate(new PKCS8EncodedKeySpec(b));if(p.getModulus().bitLength()==2048)return new KeyPair(q.generatePublic(new RSAPublicKeySpec(p.getModulus(),p.getPublicExponent())),p);}catch(Exception e){}
    KeyPairGenerator g=KeyPairGenerator.getInstance("RSA");g.initialize(new RSAKeyGenParameterSpec(2048,RSAKeyGenParameterSpec.F4));KeyPair k=g.generateKeyPair();FileOutputStream o=new FileOutputStream(f);o.write(k.getPrivate().getEncoded());o.close();return k;}
  static boolean up(int port){Socket s=new Socket();try{s.connect(new InetSocketAddress(InetAddress.getByAddress(new byte[]{127,0,0,1}),port),700);return true;}catch(IOException e){return false;}finally{try{s.close();}catch(IOException e){}}}
}
