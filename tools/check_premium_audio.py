"""Run actual Kotlin policies/tests and validate both asset decks; no Android emulation."""
from pathlib import Path
import subprocess, tempfile
root = Path(__file__).resolve().parents[1]
base = root/'app/src/main/kotlin/br/com/palavra'
with tempfile.TemporaryDirectory() as d:
    tmp=Path(d)
    (tmp/'Test.kt').write_text('package org.junit\n@Retention(AnnotationRetention.RUNTIME)\nannotation class Test\n')
    (tmp/'Main.kt').write_text('''import br.com.palavra.PremiumAudioTest
import br.com.palavra.domain.billing.PremiumCatalog
import java.io.File
fun main(args: Array<String>) {
 val methods = PremiumAudioTest::class.java.declaredMethods.filter { it.isAnnotationPresent(org.junit.Test::class.java) }.sortedBy { it.name }
 for (method in methods) { method.invoke(PremiumAudioTest()); println("PASS: " + method.name) }
 for (p in PremiumCatalog.products) {
  val words = PremiumCatalog.parse(p, File(args[0],p.asset).readText())
  check(words.size == p.count)
  println("PASS asset: ${p.sku}, ${words.size} complete cards")
 }
 println("PASS: ${methods.size} methods")
}''')
    jar=tmp/'checks.jar'
    subprocess.run(['kotlinc',str(base/'domain/billing/PremiumCatalog.kt'),str(base/'domain/audio/OfflineVoicePolicy.kt'),str(root/'app/src/test/kotlin/br/com/palavra/PremiumAudioTest.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar),str(root/'app/src/main/assets')],check=True)
