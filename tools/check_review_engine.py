"""Runs actual motor and test methods on JVM; only annotation types are stubbed.
No Room processing or persistence is emulated; real JUnit discovers the same methods.
"""
from pathlib import Path
import subprocess, tempfile
root = Path(__file__).resolve().parents[1]
base = root / 'app/src/main/kotlin/br/com/palavra'
test = root / 'app/src/test/kotlin/br/com/palavra/SimplifiedSm2Test.kt'
with tempfile.TemporaryDirectory() as tmp:
    tmp = Path(tmp)
    (tmp/'RoomAnnotations.kt').write_text('''package androidx.room
import kotlin.reflect.KClass
annotation class Entity(val tableName: String = "", val foreignKeys: Array<ForeignKey> = [], val indices: Array<Index> = [])
annotation class PrimaryKey(val autoGenerate: Boolean = false)
annotation class ForeignKey(val entity: KClass<*>, val parentColumns: Array<String>, val childColumns: Array<String>, val onDelete: Int = 0) { companion object { const val RESTRICT = 2; const val CASCADE = 5 } }
annotation class Index(vararg val value: String, val unique: Boolean = false)
''')
    (tmp/'TestAnnotation.kt').write_text('package org.junit\n@Retention(AnnotationRetention.RUNTIME)\nannotation class Test\n')
    (tmp/'Main.kt').write_text('''import br.com.palavra.SimplifiedSm2Test
fun main() {
    val methods = SimplifiedSm2Test::class.java.declaredMethods.filter { it.isAnnotationPresent(org.junit.Test::class.java) }.sortedBy { it.name }
    check(methods.size == 8)
    for (method in methods) { method.invoke(SimplifiedSm2Test()); println("PASS: " + method.name) }
    println("PASS: ${methods.size} test methods (including 42 transitions)")
}
''')
    jar = tmp/'checks.jar'
    subprocess.run(['kotlinc', str(base/'data/local/entity/Entities.kt'), str(base/'domain/review/SimplifiedSm2.kt'), str(test), *map(str,tmp.glob('*.kt')), '-include-runtime', '-d', str(jar)], check=True)
    subprocess.run(['java','-jar',str(jar)],check=True)
