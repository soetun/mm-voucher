import socket, sys, hashlib
mode = sys.argv[1]  # modern | legacy
port = int(sys.argv[2])
CHALLENGE = bytes.fromhex('0123456789abcdeffedcba9876543210')
PASSWORD = 'secret123'

def enc_word(w):
    b = w.encode()
    n = len(b)
    if n < 0x80: hdr = bytes([n])
    elif n < 0x4000: hdr = (n | 0x8000).to_bytes(2,'big')
    elif n < 0x200000: hdr = (n | 0xC00000).to_bytes(3,'big')
    else: hdr = (n | 0xE0000000).to_bytes(4,'big')
    return hdr + b

def send_sentence(conn, words):
    conn.sendall(b''.join(enc_word(w) for w in words) + b'\x00')

def read_exact(conn, n):
    data = b''
    while len(data) < n:
        chunk = conn.recv(n - len(data))
        if not chunk: raise EOFError
        data += chunk
    return data

def read_word(conn):
    b = read_exact(conn,1)[0]
    if b & 0x80 == 0: n = b
    elif b & 0xC0 == 0x80: n = ((b & 0x3F) << 8) | read_exact(conn,1)[0]
    elif b & 0xE0 == 0xC0:
        x = read_exact(conn,2); n = ((b & 0x1F) << 16) | (x[0]<<8) | x[1]
    elif b & 0xF0 == 0xE0:
        x = read_exact(conn,3); n = ((b & 0x0F) << 24) | (x[0]<<16) | (x[1]<<8) | x[2]
    elif b == 0xF0:
        n = int.from_bytes(read_exact(conn,4),'big')
    else: raise ValueError(b)
    return read_exact(conn,n).decode() if n else ''

def read_sentence(conn):
    words = []
    while True:
        w = read_word(conn)
        if w == '': return words
        words.append(w)

# IPv6 loopback: IPv4 loopback TCP from the JVM is intercepted in some sandboxes.
srv = socket.socket(socket.AF_INET6); srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
srv.bind(('::1', port)); srv.listen(1)
print('listening', mode, port, flush=True)
conn,_ = srv.accept()
users = set()
user_ids = {}
user_seq = [100]
files = {}
profiles = {'default': {'name':'default','.id':'*1'}}
profile_seq = [1]
user_profile = {}
logged_in = False
while True:
    try: words = read_sentence(conn)
    except EOFError: break
    print('RECV', words, flush=True)
    cmd = words[0]
    attrs = dict(w[1:].split('=',1) for w in words[1:] if w.startswith('=') and '=' in w[1:])
    if cmd == '/login':
        if mode == 'legacy' and 'response' not in attrs:
            send_sentence(conn, ['!done', '=ret=' + CHALLENGE.hex()])
        elif mode == 'legacy':
            expect = '00' + hashlib.md5(b'\x00' + PASSWORD.encode() + CHALLENGE).hexdigest()
            assert attrs.get('response') == expect, (attrs, expect)
            logged_in = True
            send_sentence(conn, ['!done'])
        else:
            assert attrs.get('name') == 'admin' and attrs.get('password') == PASSWORD, attrs
            logged_in = True
            send_sentence(conn, ['!done'])
    elif cmd == '/system/identity/print':
        assert logged_in
        send_sentence(conn, ['!re', '=.id=*1', '=name=MobileMaster'])
        send_sentence(conn, ['!done'])
    elif cmd == '/ip/hotspot/user/profile/print':
        q = dict(w[1:].split('=',1) for w in words[1:] if w.startswith('?') and '=' in w)
        for prof in profiles.values():
            if 'name' in q and prof.get('name') != q['name']: continue
            send_sentence(conn, ['!re'] + ['=%s=%s' % kv for kv in prof.items()])
        send_sentence(conn, ['!done'])
    elif cmd == '/ip/hotspot/user/profile/add':
        # RouterOS 6.49-valid property set; anything else traps
        allowed = {'name','rate-limit','shared-users','add-mac-cookie',
                   'mac-cookie-timeout','session-timeout','idle-timeout',
                   'keepalive-timeout','status-autorefresh','address-pool',
                   'transparent-proxy','on-login','on-logout','comment'}
        bad = set(attrs) - allowed
        if bad:
            send_sentence(conn, ['!trap', '=message=failure: unknown parameter %s' % sorted(bad)[0]])
            send_sentence(conn, ['!done'])
        elif attrs.get('name') in profiles:
            send_sentence(conn, ['!trap', '=message=failure: already have user profile with this name'])
            send_sentence(conn, ['!done'])
        else:
            profile_seq[0] += 1
            pid = '*%X' % profile_seq[0]
            profiles[attrs['name']] = dict(attrs, **{'.id': pid})
            send_sentence(conn, ['!done', '=ret=' + pid])
    elif cmd == '/ip/hotspot/user/profile/set':
        target = next((v for v in profiles.values() if v.get('.id') == attrs.get('.id')), None)
        if target is None:
            send_sentence(conn, ['!trap', '=message=no such item'])
            send_sentence(conn, ['!done'])
        else:
            target.update({k:v for k,v in attrs.items() if k != '.id'})
            send_sentence(conn, ['!done'])
    elif cmd == '/ip/hotspot/user/profile/remove':
        target = next((v for v in profiles.values() if v.get('.id') == attrs.get('.id')), None)
        if target is None:
            send_sentence(conn, ['!trap', '=message=no such item'])
            send_sentence(conn, ['!done'])
        elif target.get('name') in user_profile.values():
            send_sentence(conn, ['!trap', '=message=failure: profile is in use'])
            send_sentence(conn, ['!done'])
        else:
            del profiles[target['name']]
            send_sentence(conn, ['!done'])
    elif cmd == '/ip/hotspot/user/add':
        if attrs.get('name') in users:
            send_sentence(conn, ['!trap', '=message=failure: already have user with this name'])
            send_sentence(conn, ['!done'])
        else:
            users.add(attrs.get('name'))
            user_seq[0] += 1
            user_ids[attrs.get('name')] = '*%X' % user_seq[0]
            if attrs.get('profile'): user_profile[attrs.get('name')] = attrs['profile']
            send_sentence(conn, ['!done', '=ret=*A'])
    elif cmd == '/ip/hotspot/user/print':
        q = dict(w[1:].split('=',1) for w in words[1:] if w.startswith('?') and '=' in w)
        for name in sorted(users):
            row = {'.id': user_ids[name], 'name': name,
                   'profile': user_profile.get(name, 'default')}
            if 'name' in q and row['name'] != q['name']: continue
            if 'profile' in q and row['profile'] != q['profile']: continue
            send_sentence(conn, ['!re'] + ['=%s=%s' % kv for kv in row.items()])
        send_sentence(conn, ['!done'])
    elif cmd == '/ip/hotspot/user/remove':
        name = next((n for n, i in user_ids.items() if i == attrs.get('.id')), None)
        if name is None:
            send_sentence(conn, ['!trap', '=message=no such item'])
            send_sentence(conn, ['!done'])
        else:
            users.discard(name); del user_ids[name]; user_profile.pop(name, None)
            send_sentence(conn, ['!done'])
    elif cmd == '/ip/hotspot/profile/print':
        send_sentence(conn, ['!re', '=.id=*1', '=name=hsprof1',
                             '=html-directory=hotspot'])
        send_sentence(conn, ['!done'])
    elif cmd == '/file/print':
        q = dict(w[1:].split('=',1) for w in words[1:] if w.startswith('?') and '=' in w)
        for name, contents in files.items():
            if 'name' in q and name != q['name']: continue
            send_sentence(conn, ['!re', '=.id=*F' + str(abs(hash(name)) % 1000),
                                 '=name=' + name, '=contents=' + contents])
        send_sentence(conn, ['!done'])
    elif cmd == '/file/add':
        if attrs.get('name') in files:
            send_sentence(conn, ['!trap', '=message=failure: already have file with this name'])
            send_sentence(conn, ['!done'])
        else:
            files[attrs['name']] = attrs.get('contents', '')
            send_sentence(conn, ['!done', '=ret=*F1'])
    elif cmd == '/file/set':
        name = next((n for n in files
                     if '*F' + str(abs(hash(n)) % 1000) == attrs.get('.id')), None)
        if name is None:
            send_sentence(conn, ['!trap', '=message=no such item'])
            send_sentence(conn, ['!done'])
        else:
            files[name] = attrs.get('contents', files[name])
            send_sentence(conn, ['!done'])
    else:
        send_sentence(conn, ['!trap', '=message=no such command'])
        send_sentence(conn, ['!done'])
print('mock done, users=', users, 'profiles=', profiles, flush=True)
