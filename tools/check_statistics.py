"""Compile the actual Kotlin calculator and execute its tests; only JUnit annotation is stubbed."""
from pathlib import Path
import subprocess, tempfile
root=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as tmp:
    tmp=Path(tmp)
    (tmp/'Test.kt').write_text('package org.junit\n@Retention(AnnotationRetention.RUNTIME)\nannotation class Test\n')
    (tmp/'Main.kt').write_text('''import br.com.palavra.StatisticsCalculatorTest
fun main() {
    val methods=StatisticsCalculatorTest::class.java.declaredMethods.filter { it.isAnnotationPresent(org.junit.Test::class.java) }.sortedBy { it.name }
    check(methods.size == 10)
    for (method in methods) { method.invoke(StatisticsCalculatorTest()); println("PASS: " + method.name) }
    println("PASS: ${methods.size} methods")
}
''')
    jar=tmp/'checks.jar'
    subprocess.run(['kotlinc',str(root/'app/src/main/kotlin/br/com/palavra/domain/statistics/Statistics.kt'),str(root/'app/src/test/kotlin/br/com/palavra/StatisticsCalculatorTest.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar)],check=True)
