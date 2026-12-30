import socket,subprocess,os,shutil,threading,sys
S='/home/claude/win/sim/s'; KIT=sys.argv[1]
env={**os.environ,'PATH':'/home/claude/win/sim/bin:/usr/bin:/bin','DATA':S+'/data','KEEP':S+'/tmp','PAUSE':'1','MEM':S+'/meminfo'}
ex=lambda n:os.path.exists(S+'/'+n)
def do(a,out):
    open(S+'/adb','a').write(' '.join(a)+'\n')
    if a[:1]==['-s']: ser=a[1]; a=a[2:]
    else: ser=None
    c=a[0] if a else ''
    if c in('version','start-server','kill-server','disconnect'): return 0,b'ok\r\n'
    if c=='connect':
        open(S+'/tries','a').write('x'); 
        if a[1]!='172.28.204.242:5555' or ex('closed'): return 0,b'cannot connect\r\n'
        open(S+'/con','w'); return 0,b'connected\r\n'
    if not ex('con'): return 1,b"error: device '%s' not found\r\n"%ser.encode()
    if ex('unauth'):
        n=int(open(S+'/unauth').read()or 0)
        if n>0: open(S+'/unauth','w').write(str(n-1)); return 1,b"error: device unauthorized.\r\nThis adb server's $ADB_VENDOR_KEYS is not set\r\n"
        if n<0: return 1,b"error: device unauthorized.\r\n"
    if c=='get-state': return 0,b'device\r\n'
    if c=='push': shutil.copy(KIT+'/'+a[1],S+'/tmp/'+os.path.basename(a[2])); return 0,b'1 file pushed\r\n'
    if c=='pull': shutil.copy(S+'/installed',KIT+'/'+a[2].replace('\\','/')); return 0,b'pulled\r\n'
    if c=='install':
        if ex('nospace'): return 1,b'adb: failed to install CityHome.apk: Failure [INSTALL_FAILED_INSUFFICIENT_STORAGE]\r\n'
        shutil.copy(KIT+'/'+a[-1],S+'/installed'); open(S+'/ver','w').write('5.5.1'); return 0,b'Performing Streamed Install\r\nSuccess\r\n'
    if c=='exec-out': return 0,b'\x89PNG\r\n\x1a\nxx\n'
    if c=='reboot': open(S+'/rebooted','w'); return 0,b''
    if c=='shell':
        q=' '.join(a[1:]).replace('/data/local/tmp',S+'/tmp')
        if q=='getprop ro.product.model': return 0,(b'RMX5030' if ex('phone') else b'A133')+b'\r\n'
        if ex('drop') and ' go' in q: return 1,b'error: closed\r\n'
        p=subprocess.run(['mksh','-c',q],env=env,stdin=subprocess.DEVNULL,capture_output=True); return p.returncode&255,(p.stdout+p.stderr).replace(b'\n',b'\r\n')
    return 1,b'unknown\r\n'
def cl(s):
    b=b''
    while not b.endswith(b'\n'): b+=s.recv(4096)
    try: r,o=do([x for x in b.decode()[:-1].split('\t') if x],s)
    except Exception as e: r,o=1,repr(e).encode()
    s.sendall(bytes([r])+o); s.close()
l=socket.socket(); l.setsockopt(socket.SOL_SOCKET,socket.SO_REUSEADDR,1); l.bind(('127.0.0.1',7788)); l.listen(20); print('up',flush=True)
while True: s,_=l.accept(); threading.Thread(target=cl,args=(s,),daemon=True).start()
