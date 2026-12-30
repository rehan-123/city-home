import json,sys
P=["com.autolauncher.motorcar","com.htetznaing.adbotg","com.android.printspooler","com.android.printservice.recommendation","com.android.dreams.basic","com.android.bookmarkprovider","com.android.providers.partnerbookmarks","com.tw.bug.report","com.dofun.dofunweather.main","com.android.nfc","com.tw.service","com.zjinnova.zlink","com.tw.reverse","com.tw.bt","com.android.systemui"]
s=dict(pk={p:True for p in P},up=["com.android.systemui","com.tw.service","com.android.bluetooth","com.tw.reverse","com.zjinnova.zlink","com.tw.bt"],home="com.dofun.variety/com.dofun.overseasvariety.Launcher",policy="immersive.navigation=*",secure=True,keys=[],allow=True,asked=0,log=[])
s.update(json.loads(sys.argv[2]) if len(sys.argv)>2 else {}); json.dump(s,open(sys.argv[1],'w'))
