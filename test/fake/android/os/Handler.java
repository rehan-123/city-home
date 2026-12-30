package android.os;
public class Handler{final java.util.concurrent.ScheduledThreadPoolExecutor x=new java.util.concurrent.ScheduledThreadPoolExecutor(1);public boolean post(Runnable r){x.execute(r);return true;}}
