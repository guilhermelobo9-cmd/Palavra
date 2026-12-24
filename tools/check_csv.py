"""Compile and run actual parser and pure Kotlin tests; no Android SDK required."""
from pathlib import Path
import subprocess, tempfile
root = Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as directory:
    tmp = Path(directory)
    (tmp/'Test.kt').write_text('package org.junit\n@Retention(AnnotationRetention.RUNTIME)\nannotation class Test\n')
    (tmp/'Main.kt').write_text('''import br.com.palavra.CsvDeckParserTest
fun main() {
 val methods = CsvDeckParserTest::class.java.declaredMethods.filter { it.isAnnotationPresent(org.junit.Test::class.java) }.sortedBy { it.name }
 for (method in methods) { method.invoke(CsvDeckParserTest()); println("PASS: " + method.name) }
 println("PASS: ${methods.size} methods")
}''')
    jar = tmp/'checks.jar'
    subprocess.run(['kotlinc',str(root/'app/src/main/kotlin/br/com/palavra/data/content/CsvDeckParser.kt'),str(root/'app/src/test/kotlin/br/com/palavra/CsvDeckParserTest.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar)],check=True)
