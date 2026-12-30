package android.provider;public class Settings{public static class Global{public static int adb=1;public static int getInt(Object r,String k,int d){return k.equals("adb_enabled")?adb:d;}}}
