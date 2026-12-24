"""Compile Portuguese catalog and parser; no Android runtime."""
from pathlib import Path
import subprocess, tempfile
root=Path(__file__).resolve().parents[1]
base=root/'app/src/main/kotlin/br/com/palavra'
with tempfile.TemporaryDirectory() as tmp:
    tmp=Path(tmp)
    word=(base/'data/repository/PalavraRepository.kt').read_text().split('data class NewWord(',1)[1].split('/** Contrato',1)[0]
    (tmp/'Word.kt').write_text('package br.com.palavra.data.repository\ndata class NewWord('+word)
    (tmp/'Main.kt').write_text('''import br.com.palavra.data.content.*
import java.io.File
fun main(args: Array<String>) {
    val assets=File(args[0]); val seen=mutableSetOf<String>(); var count=0
    for (spec in PortugueseCatalog.all) {
        val words=BundledDeckParser.parse(File(assets,spec.asset).readText(), spec.count)
        check(words.size==spec.count)
        check(words.all { it.termo.isNotBlank() && it.traducao.isNotBlank() && !it.exemplo.isNullOrBlank() && !it.classeGramatical.isNullOrBlank() && it.tags.isNotEmpty() })
        check(words.all { seen.add(it.termo.lowercase()) })
        check(PortugueseCatalog.isPublic(spec.name,"pt-BR","pt-BR",false,false))
        count += words.size
        println("PASS: ${spec.name}: ${words.size} cards")
    }
    check(PortugueseCatalog.all.size==4 && count==132 && seen.size==132)
    val pairs=BundledDeckParser.parse(File(assets, PortugueseCatalog.paronyms.asset).readText(), PortugueseCatalog.paronyms.count).joinToString("\\n") { it.termo.lowercase() }
    listOf("ratificar","retificar","eminente","iminente","descrição","discrição","deferir","diferir","flagrante","fragrante").forEach { check(it in pairs) }
    println("PASS: 132 native Portuguese cards across four decks")
}''')
    jar=tmp/'checks.jar'
    subprocess.run(['kotlinc',str(base/'data/content/BundledDeckParser.kt'),str(base/'data/content/PortugueseCatalog.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar),str(root/'app/src/main/assets')],check=True)
