import tempfile, xml.etree.ElementTree as ET
from integrate import Path, integrate, hook, src
root=ET.parse(src/'AndroidManifest.xml')
assert any('android.intent.category.HOME' in e.attrib.values() for e in root.iter('category'))
with tempfile.TemporaryDirectory() as temp:
    d=Path(temp)
    p=d/'device/samsung/a53x/lineage_a53x.mk'
    p.parent.mkdir(parents=True)
    p.write_text('PRODUCT_NAME := lineage_a53x')
    integrate(d)
    integrate(d)
    assert p.read_text().count(hook)==1
    f=d/'vendor/nexusvr/nexus.mk'
    assert 'PRODUCT_PACKAGES += NexusHome' in f.read_text()
    f.write_text('local edits')
    try: integrate(d)
    except ValueError: pass
    else: raise AssertionError('conflict missed')
    assert f.read_text()=='local edits'
    p.write_text('PRODUCT_NAME := other')
    try: integrate(d)
    except ValueError: pass
    else: raise AssertionError('wrong target')
print('Manifest, integration, repeat, conflict and wrong target checks passed')

import json,zipfile
from verify import verify
profile=json.loads((src/'optics.json').read_text())
assert profile['lensDiameterMm']==40 and profile['focalMm']==55
for ipd in range(52,77):
    assert ipd>40 and ipd+40<profile['panelWidthMm']
with tempfile.TemporaryDirectory() as temp:
    out=Path(temp)
    app=out/'product/app/NexusHome/NexusHome.apk'
    app.parent.mkdir(parents=True)
    app.touch()
    config=out/'product/etc/nexus-optics.json'
    config.parent.mkdir()
    config.write_bytes((src/'optics.json').read_bytes())
    ota=out/'fixture.zip'
    for name,payload in [('a53x',True),('wrong',True),('a53x',False)]:
        with zipfile.ZipFile(ota,'w') as z:
            z.writestr('META-INF/com/android/metadata','pre-device='+name)
            if payload:z.writestr('payload.bin','test')
        try: result=verify(out,ota)
        except ValueError: assert name!='a53x' or not payload
        else: assert name=='a53x' and payload and len(result)==64
print('Geometry and synthetic archive checks passed')
