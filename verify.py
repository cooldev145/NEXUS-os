"""Check installer identity and staged files without flashing a phone."""
import hashlib, sys, zipfile
from pathlib import Path

def verify(out, ota):
    if not (out/'product/app/NexusHome/NexusHome.apk').is_file():
        raise ValueError("Missing staged NexusHome")
    if (out/'product/etc/nexus-optics.json').read_bytes() != (Path(__file__).parent/'rom/optics.json').read_bytes():
        raise ValueError('Profile mismatch')
    with zipfile.ZipFile(ota) as z:
        props=dict(row.split('=',1) for row in z.read('META-INF/com/android/metadata').decode().splitlines() if '=' in row)
        if 'a53x' not in props.get('pre-device','').split('|'):
            raise ValueError("Wrong or absent OTA device")
        if not any(n in z.namelist() for n in ('payload.bin','system.new.dat.br','system.new.dat','system.img')):
            raise ValueError("No recognized system payload")
        if z.testzip(): raise ValueError("Corrupted ZIP")
    sha=hashlib.sha256()
    with ota.open('rb') as f:
        for b in iter(lambda:f.read(1048576),b''): sha.update(b)
    return sha.hexdigest()
if __name__=='__main__':
    out=Path(sys.argv[1])
    files=list(out.glob('lineage-24.0-*-a53x.zip'))
    if len(files)!=1 or files[0].stat().st_mtime_ns < Path(sys.argv[2]).stat().st_mtime_ns:
        raise SystemExit("Expected exactly one fresh a53x installer")
    apk=files[0]
    digest=verify(out,apk)
    apk.with_suffix('.zip.sha256').write_text(digest+'  '+apk.name+'\n')
    print(apk, digest)
