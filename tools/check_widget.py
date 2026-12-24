"""Runs actual pure Kotlin widget command policy; JUnit annotation stub only."""
from pathlib import Path
import subprocess, tempfile
root=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as tmp:
    tmp=Path(tmp)
    (tmp/'Test.kt').write_text('package org.junit\n@Retention(AnnotationRetention.RUNTIME)\nannotation class Test\n')
    (tmp/'Main.kt').write_text('''import br.com.palavra.WidgetPolicyTest
fun main() {
    val methods=WidgetPolicyTest::class.java.declaredMethods.filter { it.isAnnotationPresent(org.junit.Test::class.java) }.sortedBy { it.name }
    check(methods.size == 7)
    for (method in methods) { method.invoke(WidgetPolicyTest()); println("PASS: " + method.name) }
    println("PASS: ${methods.size} methods")
}
''')
    jar=tmp/'checks.jar'
    subprocess.run(['kotlinc',str(root/'app/src/main/kotlin/br/com/palavra/widget/WidgetPolicy.kt'),str(root/'app/src/test/kotlin/br/com/palavra/WidgetPolicyTest.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar)],check=True)
