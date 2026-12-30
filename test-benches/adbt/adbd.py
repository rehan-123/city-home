"""A pretend stereo: the ADB device protocol as Android 10 speaks it (sha1-RSA auth, checksums, legacy shell:), with apps that can be switched off."""
import socket,struct,threading,sys,os,hashlib,base64,json,time,re
CNXN,AUTH,OPEN,OKAY,CLSE,WRTE=0x4e584e43,0x48545541,0x4e45504f,0x59414b4f,0x45534c43,0x45545257
st=json.load(open(sys.argv[2])); SF=sys.argv[2]
def save(): json.dump(st,open(SF,'w'),indent=1)
def b2i(b): return int.from_bytes(b,'little')
def parse(pk):
    d=base64.b64decode(pk.split(b' ')[0].rstrip(b'\0')); assert len(d)==524,len(d)
    words,n0=struct.unpack('<II',d[:8]); n=b2i(d[8:264]); rr=b2i(d[264:520]); e=struct.unpack('<I',d[520:])[0]
    assert words==64 and rr==pow(2,4096,n) and (n*n0+1)%(1<<32)==0 and e==65537 and n.bit_length()==2048
    return n,e
def check(sig,tok,k):
    n,e=k; m=pow(int.from_bytes(sig,'big'),e,n).to_bytes(256,'big')
    return m==b'\0\1'+b'\xff'*(256-3-35)+b'\0'+bytes.fromhex('3021300906052b0e03021a05000414')+tok
def sh(c):
    st['log'].append(c); out=''
    m=re.match(r'for p in (.*?); do',c)
    if m: out=''.join('up:%s\n'%p for p in m[1].split() if p in st['up'])
    elif c.startswith('pm list packages'):
        a=c.split(); d='-d' in a; f=a[-1] if a[-1] not in('packages','-d') else ''
        out=''.join('package:%s\n'%p for p,on in st['pk'].items() if f in p and (not d or not on))
    elif c.startswith('pm disable-user --user 0 '):
        p=c.split()[-1]
        if p in st.get('refuse',[]): out='java.lang.SecurityException: Shell cannot change component state\n'
        else: st['pk'][p]=False; out='Package %s new state: disabled-user\n'%p; v=st.get('breaks',{}).get(p); 
        if p in st.get('breaks',{}) and st['breaks'][p] in st['up']: st['up'].remove(st['breaks'][p])
    elif c.startswith('pm enable '):
        p=c.split()[-1]; st['pk'][p]=True; out='Package %s new state: enabled\n'%p; v=st.get('breaks',{}).get(p)
        if v and v not in st['up']: st['up'].append(v)
    elif c.startswith('cmd package set-home-activity'): st['home']=c.split()[-1]; out='Success\n'
    elif c.startswith('cmd package resolve-activity'): out='priority=0\n%s\n'%st['home']
    elif c.startswith('settings delete'): st['policy']=None; out='Deleted 1 rows\n'
    elif c.startswith(('pm grant','cmd notification')): pass
    elif c=='big': out='x'*100000+'\nend\n'
    elif c=='slow': time.sleep(30)
    else: out='sh: not found: '+c+'\n'
    save(); return out.replace('\n','\r\n').encode()
def client(s):
    def send(c,a,b,d=b''): s.sendall(struct.pack('<6I',c,a,b,len(d),sum(d)&0xffffffff,c^0xffffffff)+d)
    def rd(n):
        b=b''
        while len(b)<n:
            q=s.recv(n-len(b))
            if not q: raise EOFError
            b+=q
        return b
    def read():
        c,a,b,n,ck,mg=struct.unpack('<6I',rd(24)); assert mg==c^0xffffffff; d=rd(n); assert ck==0 and ver[0]>0x01000000 or ck==sum(d)&0xffffffff,'checksum'; return c,a,b,d
    ver=[0x01000000]; ok=False; tok=os.urandom(20); rid=0
    try:
        while True:
            c,a,b,d=read()
            if c==CNXN:
                ver[0]=min(a,0x01000000)
                if st['secure'] and not ok: tok=os.urandom(20); send(AUTH,1,0,tok)
                else: send(CNXN,0x01000000,4096,b'device::ro.product.name=t100;ro.product.model=A133;')
            elif c==AUTH and a==2:
                if any(check(d,tok,parse(k.encode())) for k in st['keys']): ok=True; send(CNXN,0x01000000,4096,b'device::ro.product.model=A133;')
                else: tok=os.urandom(20); send(AUTH,1,0,tok)
            elif c==AUTH and a==3:
                k=parse(d); st['asked']+=1; save(); time.sleep(st.get('think',.3))
                if st['allow']: st['keys'].append(d.rstrip(b'\0').decode()); save(); ok=True; send(CNXN,0x01000000,4096,b'device::ro.product.model=A133;')
                # Android sends nothing at all if the driver says no
            elif c==OPEN:
                assert ok or not st['secure']; rid+=1; name=d.rstrip(b'\0').decode()
                if not name.startswith('shell:'): send(CLSE,0,a); continue
                send(OKAY,rid,a); o=sh(name[6:])
                for i in range(0,len(o),4096):
                    send(WRTE,rid,a,o[i:i+4096]); q=read(); assert q[0]==OKAY and q[1]==a and q[2]==rid,q
                send(CLSE,rid,a)
            elif c==CLSE: pass
    except (EOFError,ConnectionError): pass
    except AssertionError as e: print('PROTOCOL ERROR',repr(e),flush=True); s.close()
l=socket.socket(); l.setsockopt(socket.SOL_SOCKET,socket.SO_REUSEADDR,1); l.bind(('127.0.0.1',int(sys.argv[1]))); l.listen(5); print('up',flush=True)
while True: c,_=l.accept(); threading.Thread(target=client,args=(c,),daemon=True).start()
