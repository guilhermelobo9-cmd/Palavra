"""Compile Kotlin lesson models, widget question policy and bundled content; no Android runtime."""
from pathlib import Path
import tempfile,subprocess
root=Path(__file__).resolve().parents[1]; b=root/'app/src/main/kotlin/br/com/palavra'
with tempfile.TemporaryDirectory() as tmp:
 t=Path(tmp)
 word=(b/'data/repository/PalavraRepository.kt').read_text().split('data class NewWord(',1)[1].split('/** Contrato',1)[0]
 (t/'Word.kt').write_text('package br.com.palavra.data.repository\ndata class NewWord('+word)
 (t/'Test.kt').write_text('package org.junit\nannotation class Test\n')
 (t/'Main.kt').write_text('''import java.io.File
import br.com.palavra.WorldPolicyTest
import br.com.palavra.data.content.*
fun main(args:Array<String>){
 val tests=WorldPolicyTest(); tests.lessonsComplete();tests.invalidQuestionRejected();tests.roomClock();tests.memoryAids();tests.clozeOnlyWhenSafe(); println("PASS: 5 world policy test methods; 46 questions, 10 memory aids, widget cloze safeguards")
 val assets=File(args[0]); val seen=mutableSetOf<Pair<String,String>>()
 for(spec in FreeStudyCatalog.all){ val words=BundledDeckParser.parse(File(assets,spec.asset).readText(),spec.count); check(words.all{seen.add("en-US" to it.termo.lowercase(java.util.Locale.ROOT))}) }
 val names=mutableSetOf<String>(); var count=0
 for(spec in WorldCatalog.all){ val words=BundledDeckParser.parse(File(assets,spec.asset).readText(),spec.count);check(names.add(spec.name));check(words.all{seen.add(spec.target to it.termo.lowercase(java.util.Locale.ROOT))});count+=words.size;println("PASS: ${spec.name} · ${words.size} cards") }
 check(count==381 && seen.size==901 && WorldCatalog.all.size==13); println("PASS: 901 unique free cards by language and 26 free decks")
}''')
 jar=t/'world.jar'
 files=['domain/world/WorldLessons.kt','domain/practice/PracticePolicy.kt','widget/WidgetQuestionPolicy.kt','data/content/BundledDeckParser.kt','data/content/FreeStudyCatalog.kt','data/content/WorldCatalog.kt']
 subprocess.run(['kotlinc',*[str(b/f) for f in files],str(root/'app/src/test/kotlin/br/com/palavra/WorldPolicyTest.kt'),*map(str,t.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
 subprocess.run(['java','-jar',str(jar),str(root/'app/src/main/assets')],check=True)
