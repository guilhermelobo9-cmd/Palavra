from pathlib import Path
import subprocess, tempfile
root = Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as tmp:
    tmp = Path(tmp)
    (tmp/'Test.kt').write_text('package org.junit\n@Retention(AnnotationRetention.RUNTIME)\nannotation class Test\n')
    (tmp/'Main.kt').write_text('''import br.com.palavra.WidgetLayoutPolicyTest
fun main() {
    val methods = WidgetLayoutPolicyTest::class.java.declaredMethods.filter { it.isAnnotationPresent(org.junit.Test::class.java) }.sortedBy { it.name }
    check(methods.size == 6)
    for (method in methods) { method.invoke(WidgetLayoutPolicyTest()); println("PASS: " + method.name) }
}
''')
    jar = tmp/'checks.jar'
    subprocess.run(['kotlinc',str(root/'app/src/main/kotlin/br/com/palavra/widget/WidgetLayoutPolicy.kt'),str(root/'app/src/test/kotlin/br/com/palavra/WidgetLayoutPolicyTest.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar)],check=True)
