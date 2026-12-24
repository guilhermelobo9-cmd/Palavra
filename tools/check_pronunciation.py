"""Run pronunciation policy tests in Kotlin/JVM; no Android runtime."""
from pathlib import Path
import subprocess, tempfile
root = Path(__file__).resolve().parents[1]
base = root/'app/src/main/kotlin/br/com/palavra'
with tempfile.TemporaryDirectory() as tmp:
    tmp = Path(tmp)
    (tmp/'Test.kt').write_text('package org.junit\n@Retention(AnnotationRetention.RUNTIME)\nannotation class Test\n')
    (tmp/'Main.kt').write_text('''import br.com.palavra.PronunciationPolicyTest
fun main() {
    val methods = PronunciationPolicyTest::class.java.declaredMethods.filter { it.isAnnotationPresent(org.junit.Test::class.java) }.sortedBy { it.name }
    check(methods.size == 3)
    for (method in methods) { method.invoke(PronunciationPolicyTest()); println("PASS: " + method.name) }
}
''')
    jar = tmp/'checks.jar'
    subprocess.run(['kotlinc', str(base/'domain/audio/PronunciationPolicy.kt'), str(root/'app/src/test/kotlin/br/com/palavra/PronunciationPolicyTest.kt'), *map(str, tmp.glob('*.kt')), '-include-runtime', '-d', str(jar)], check=True)
    subprocess.run(['java', '-jar', str(jar)], check=True)
