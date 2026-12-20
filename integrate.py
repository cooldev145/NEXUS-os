from pathlib import Path
import sys, shutil
src = Path(__file__).resolve().parent / 'rom'
hook = '$(call inherit-product, vendor/nexusvr/nexus.mk)'
def integrate(root):
    product = root/'device/samsung/a53x/lineage_a53x.mk'
    original = product.read_bytes()
    if b'lineage_a53x' not in original:
        raise ValueError("Unrecognized product")
    dest = root/'vendor/nexusvr'
    if dest.exists():
        for f in src.rglob('*'):
            if f.is_file() and (dest/f.relative_to(src)).read_bytes()!=f.read_bytes():
                raise ValueError("Existing Nexus files differ. Review manually.")
    else:
        shutil.copytree(src,dest)
    if hook.encode() not in original.splitlines():
        product.write_bytes(original+b'\n'+hook.encode()+b'\n')
if __name__=='__main__':
    integrate(Path(sys.argv[1]).resolve())
