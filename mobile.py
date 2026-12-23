"""Build a signed GitHub Pages release without rebuilding Android."""
from pathlib import Path
from base64 import b64encode
from cryptography.hazmat.primitives.serialization import pkcs12
from cryptography.hazmat.primitives.asymmetric import padding
from cryptography.hazmat.primitives import hashes
import json,os,re
key,cert,_=pkcs12.load_key_and_certificates(Path('work/key.p12').read_bytes(),os.environ['LUMO_PASS'].encode())
files={n:Path(n).read_text() for n in ('app.js','style.css','index.html')}
v=int(re.search(r'const MOBILE=(\d+);',files['app.js'])[1])
assert v>700
for n in ('style.css','app.js'):
 assert '"'+n+'"' in files['index.html']
 files['index.html']=files['index.html'].replace('"'+n+'"','"'+n+'?rev='+str(v)+'"')
data=json.dumps(dict(files,version=v,api=1),ensure_ascii=False,separators=(',',':')).encode()
sig=key.sign(b'Lumo-Mobile-v1\n'+data,padding.PKCS1v15(),hashes.SHA256())
cert.public_key().verify(sig,b'Lumo-Mobile-v1\n'+data,padding.PKCS1v15(),hashes.SHA256())
out=json.dumps(dict(payload=b64encode(data).decode(),signature=b64encode(sig).decode()))
assert len(out)<1500000
Path('mobile-v1.json').write_text(out)
