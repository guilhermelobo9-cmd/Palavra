"""Desktop checks for new lesson definitions and asset integrity; not Android UI tests."""
from pathlib import Path
import subprocess, tempfile, zipfile
from PIL import Image
root=Path(__file__).resolve().parents[1]
base=root/'app/src/main/kotlin/br/com/palavra'
with tempfile.TemporaryDirectory() as d:
 p=Path(d); (p/'Main.kt').write_text('''import br.com.palavra.domain.world.*
fun main(){
 val lessons=VillageLessons.all
 check(lessons.size==10 && lessons.map{it.title}.distinct().size==10)
 check(lessons.count{it.kind==VillageKind.ORDER}==2)
 check(lessons.filter{it.kind==VillageKind.LISTEN}.all{it.speech!=null})
 check(lessons.filter{it.kind==VillageKind.CHOICE||it.kind==VillageKind.VISUAL}.all{it.answer in it.choices})
 check(runCatching{VillageLesson("x",VillageKind.ORDER,"p","a | b","e",listOf("a","c"))}.isFailure)
 check(runCatching{VillageLesson("x",VillageKind.LISTEN,"p","a","e")}.isFailure)
 check(runCatching{VillageLesson("x",VillageKind.CHOICE,"p","a","e",listOf("b","c"))}.isFailure)
 println("PASS: 10 lesson models, valid answer/order/audio invariants, 3 negative cases")
}''')
 subprocess.run(['kotlinc',str(base/'domain/world/VillageLessons.kt'),str(p/'Main.kt'),'-include-runtime','-d',str(p/'checks.jar')],check=True)
 subprocess.run(['java','-jar',str(p/'checks.jar')],check=True)
res=root/'app/src/main/res'
for name in ['vila','cafe','biblioteca','escrivaninha']:
 with Image.open(res/'drawable-nodpi'/f'palavra_scene_{name}.webp') as im:
  assert im.size==(768,512);im.verify()
for name in ['rain','fire','forest']:
 p=res/'raw'/f'palavra_{name}.ogg';assert p.read_bytes().startswith(b'OggS')
print('PASS: 4 WebP scenes, 3 Ogg audio resources')
