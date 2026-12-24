"""Compile and run real Kotlin parser/catalog on desktop. Does not run Room or UI."""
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
import java.util.Locale
fun main(args: Array<String>) {
    val assets=File(args[0]); val seen=mutableSetOf<String>()
    for (spec in FreeStudyCatalog.all) {
        val text=File(assets,spec.asset).readText()
        val words=BundledDeckParser.parse(text,spec.count)
        check(words.size==spec.count)
        check(words.all { it.termo.isNotBlank() && it.traducao.isNotBlank() && !it.exemplo.isNullOrBlank() && !it.classeGramatical.isNullOrBlank() && it.tags.isNotEmpty() })
        check(words.all { seen.add(it.termo.lowercase(Locale.ROOT)) })
        if (spec==FreeStudyCatalog.slang) check(words.all { "informal" in it.tags })
        check(runCatching { BundledDeckParser.parse(text,spec.count+1) }.isFailure)
        val lines=text.trimEnd().lines()
        check(runCatching { BundledDeckParser.parse((lines.dropLast(1)+lines[1]).joinToString("\\n"),spec.count) }.isFailure)
        check(runCatching { BundledDeckParser.parse((lines.take(1)+lines[1].replaceFirst("\\t","\\t\\t")+lines.drop(2)).joinToString("\\n"),spec.count) }.isFailure)
        check(FreeStudyCatalog.isPublic(spec.name,"pt-BR","en-US",false,false))
        check(!FreeStudyCatalog.isPublic(spec.name,"pt-BR","en-US",true,false))
        check(!FreeStudyCatalog.isPublic(spec.name,"pt-BR","en-US",false,true))
        check(!FreeStudyCatalog.isPublic(spec.name,"pt-BR","es-ES",false,false))
        println("PASS: ${spec.name}: ${words.size} valid records, invalid counts, duplicates, invalid rows, privacy")
    }
    check(seen.size==520)
    check(!FreeStudyCatalog.isPublic("Unknown","pt-BR","en-US",false,false))
    println("PASS: 520 unique free terms across thirteen decks; unknown deck protected")
}''')
    jar=tmp/'checks.jar'
    subprocess.run(['kotlinc',str(base/'data/content/BundledDeckParser.kt'),str(base/'data/content/FreeStudyCatalog.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar),str(root/'app/src/main/assets')],check=True)
