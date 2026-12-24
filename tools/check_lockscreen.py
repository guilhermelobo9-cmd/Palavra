"""Run actual pure Kotlin policy plus static privacy/integration checks; not Android emulation."""
from pathlib import Path
import subprocess, tempfile, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
widget=root/'app/src/main/kotlin/br/com/palavra/widget'
with tempfile.TemporaryDirectory() as tmp:
    tmp=Path(tmp)
    (tmp/'Test.kt').write_text('package org.junit\n@Retention(AnnotationRetention.RUNTIME)\nannotation class Test\n')
    (tmp/'Main.kt').write_text('''import br.com.palavra.LockScreenPolicyTest
fun main() {
    val methods=LockScreenPolicyTest::class.java.declaredMethods.filter { it.isAnnotationPresent(org.junit.Test::class.java) }.sortedBy { it.name }
    check(methods.size == 8)
    for (method in methods) { method.invoke(LockScreenPolicyTest()); println("PASS: " + method.name) }
    println("PASS: ${methods.size} methods")
}
''')
    jar=tmp/'checks.jar'
    subprocess.run(['kotlinc',str(widget/'WidgetPolicy.kt'),str(widget/'LockScreenPolicy.kt'),str(root/'app/src/test/kotlin/br/com/palavra/LockScreenPolicyTest.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar)],check=True)
a='{http://schemas.android.com/apk/res/android}'
res=root/'app/src/main/res/xml'
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
app=manifest.find('application')
protected=ET.parse(res/'palavra_protected_widget_info.xml').getroot()
home=ET.parse(res/'palavra_widget_info.xml').getroot()
assert 'keyguard' in protected.attrib[a+'widgetCategory'].split('|')
assert 'not_keyguard' in home.attrib[a+'widgetCategory'].split('|')
assert protected.attrib[a+'initialKeyguardLayout']==protected.attrib[a+'initialLayout']
receiver=next(r for r in app.findall('receiver') if r.attrib[a+'name']=='.widget.ProtectedWidgetReceiver')
assert receiver.attrib[a+'exported']=='false' and receiver.find('meta-data').attrib[a+'resource']=='@xml/palavra_protected_widget_info'
review=next(r for r in app.findall('activity') if r.attrib[a+'name']=='.ui.review.ReviewActivity')
assert review.attrib[a+'showWhenLocked']=='false' and review.attrib[a+'turnScreenOn']=='false'
assert not any(p.attrib.get(a+'name') in ('android.permission.SYSTEM_ALERT_WINDOW','android.permission.DISABLE_KEYGUARD','android.permission.USE_FULL_SCREEN_INTENT') for p in manifest.findall('uses-permission'))
ui=(widget/'ProtectedWidget.kt').read_text()
assert 'traducao' not in ui and 'WidgetCommand.REVEAL' not in ui and 'WidgetCommand.ACERTEI' not in ui
assert 'actionStartActivity(intent)' in ui and 'ReviewNotifications.REVEAL else ReviewNotifications.OPEN' in ui
shared=(widget/'SharedReview.kt').read_text()
assert 'includeAnswer = false' in shared and 'if (includeAnswer) db.cards().answer' in shared
assert 'ProtectedCard(it.sessionId, it.stimulus.cardId' in shared
refresh=(widget/'WidgetRefresh.kt').read_text()
assert 'refresh(context, PalavraWidgetReceiver::class.java' in refresh and 'refresh(context, ProtectedWidgetReceiver::class.java' in refresh
print('PASS: XML, registration, privacy projection and dual refresh wiring (static checks)')
