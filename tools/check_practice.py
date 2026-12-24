"""Run actual pure Kotlin practice policies and JUnit-style tests; no Android runtime."""
from pathlib import Path
import subprocess, tempfile
root=Path(__file__).resolve().parents[1]; base=root/'app/src/main/kotlin/br/com/palavra/domain/practice'
with tempfile.TemporaryDirectory() as tmp:
    t=Path(tmp)
    (t/'Test.kt').write_text('package org.junit\nannotation class Test\n')
    (t/'Main.kt').write_text('''import br.com.palavra.PracticePolicyTest
fun main() { val t = PracticePolicyTest(); t.blanksExactOccurrences(); t.skipsMissingAndInflected(); t.escapesRegexCharacters(); t.feedbackNonPunitive(); t.dictionaryRestrictedToKnownSense(); println("PASS: 5 practice test methods") }''')
    jar=t/'practice.jar'
    subprocess.run(['kotlinc',*map(str,base.glob('*.kt')),str(root/'app/src/test/kotlin/br/com/palavra/PracticePolicyTest.kt'),*map(str,t.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar)],check=True)
