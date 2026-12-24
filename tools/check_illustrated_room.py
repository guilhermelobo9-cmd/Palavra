"""Offline asset and shortcut geometry checks; not an Android UI test."""
from pathlib import Path
from PIL import Image
root = Path(__file__).resolve().parents[1]
asset = root / 'app/src/main/res/drawable-nodpi/casa_do_saber_ilustrada.webp'
with Image.open(asset) as im:
    assert im.size == (627, 355)
    im.verify()
assert asset.stat().st_size < 150_000
# Printed badge bounds in the approved crop, in pixel coordinates.
badges = {'library':(516,11,614,45), 'cafe':(14,305,98,343), 'study':(516,305,614,343)}
for width in [240, 280, 320, 360, 480, 600, 840]:
    height = width * 355 / 627
    tw, th = max(48,width*.19),max(48,height*.15)
    margin=width*.012
    targets = {'library':(width-margin-tw,0,width-margin,th), 'cafe':(margin,height-th,margin+tw,height), 'study':(width-margin-tw,height-th,width-margin,height)}
    for k, b in badges.items():
        a = targets[k]; scaled=[b[0]*width/627,b[1]*height/355,b[2]*width/627,b[3]*height/355]
        assert a[0] <= scaled[0] and a[1] <= scaled[1] and a[2] >= scaled[2] and a[3] >= scaled[3], (width,k,a,scaled)
        assert a[2]-a[0] >= 47.999 and a[3]-a[1] >= 47.999
    assert targets['cafe'][2] < targets['study'][0]
    assert targets['library'][3] < targets['study'][1]
print('PASS: approved image and 21 badge targets over seven simulated widths; no overlapping hotspots')
src=(root/'app/src/main/kotlin/br/com/palavra/ui/world/WorldScreen.kt').read_text()
assert 'painterResource(R.drawable.casa_do_saber_ilustrada)' in src
assert 'RoomHotspot("Abrir biblioteca"' in src and 'RoomHotspot("Abrir café do Lobinho"' in src and 'RoomHotspot("Abrir treino livre"' in src
assert 'if (!quiet)' in src and 'if (classicRoom)' in src
assert 'role = Role.Button' in src and 'contentDescription = label' in src
assert all('R.drawable.palavra_ic_'+i in src for i in ('library','coffee','pen'))
print('PASS: source references asset, three actions, accessible labels, classic and simplified options')
