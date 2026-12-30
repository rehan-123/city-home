package android.content.res;
public class AssetManager{public java.io.InputStream open(String n)throws java.io.IOException{return new java.io.ByteArrayInputStream("intro 0 60\npark 60 90\nleave 150 20\ndrive 170 40\nwake 210 20\ndive 230 30\nbye 260 20\n".getBytes());}public AssetFileDescriptor openFd(String n)throws java.io.IOException{return new AssetFileDescriptor();}}
