from pathlib import Path
import tempfile, subprocess
root=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as tmp:
    tmp=Path(tmp)
    (tmp/'Main.kt').write_text('''import br.com.palavra.domain.schedule.*
import java.time.ZonedDateTime
fun main() {
  val t=ZonedDateTime.parse("2026-12-17T08:00:00-03:00[America/Sao_Paulo]")
  fun at(now:ZonedDateTime, limit:Int=12)=ExposurePolicy.latest(now,480,1320,120,limit)
  check(at(t).id == CycleSchedule.current(t,480,1320,120)!!.id)
  check(at(t.plusMinutes(119)) == at(t))
  check(at(t.plusHours(2)).ordinal == at(t).ordinal+1)
  check(at(t.plusHours(15)) == at(t.plusHours(12)))
  check(at(t.minusHours(1)).start.toLocalDate() == t.toLocalDate().minusDays(1))
  check(at(t.plusHours(12),2) == at(t.plusHours(2),2))
  check(ExposurePolicy.index(at(t),1)==0)
  check(ExposurePolicy.index(at(t),941) in 0..940)
  check(ExposurePolicy.index(at(t.plusHours(2)),941) == (ExposurePolicy.index(at(t),941)+1)%941)
  val midnight=t.withHour(0)
  val overnight=ExposurePolicy.latest(midnight,1320,360,120,12)
  check(overnight.id == CycleSchedule.current(midnight,1320,360,120)!!.id)
  check(ExposurePolicy.latest(midnight.plusMinutes(119),1320,360,120,12)==overnight)
  check(ExposurePolicy.latest(midnight.withHour(12),1320,360,120,12).start.hour==4)
  check(at(t.plusDays(1),2).ordinal == at(t.plusHours(2),2).ordinal + 1)
  println("PASS: 13 exposure policy assertions")
}''')
    src=root/'app/src/main/kotlin/br/com/palavra/domain/schedule'
    subprocess.run(['kotlinc',str(src/'CycleSchedule.kt'),str(src/'ExposurePolicy.kt'),str(tmp/'Main.kt'),'-include-runtime','-d',str(tmp/'check.jar')],check=True)
    subprocess.run(['java','-jar',str(tmp/'check.jar')],check=True)
