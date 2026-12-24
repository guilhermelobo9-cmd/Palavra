package br.com.palavra
import br.com.palavra.domain.world.*
import br.com.palavra.widget.WidgetQuestionPolicy
import org.junit.Test
class WorldPolicyTest {
    @Test fun lessonsComplete() {
        check(WorldLessons.dialogues.size == 6 && WorldLessons.dialogues.sumOf { it.turns.size } == 18)
        check(WorldLessons.grammar.size == 12 && WorldLessons.confusions.size == 10 && WorldLessons.chronicles.size == 6)
        val all = WorldLessons.dialogues.flatMap { it.turns } + WorldLessons.grammar + WorldLessons.confusions + WorldLessons.chronicles.map { it.question }
        check(all.size == 46 && all.all { it.correct in it.options.indices && it.explanation.isNotBlank() })
    }
    @Test fun invalidQuestionRejected() { check(runCatching { Question("test",listOf("a","a"),1,"why") }.isFailure); check(runCatching { Question("test",listOf("a","b"),2,"why") }.isFailure) }
    @Test fun roomClock() { check((0..23).groupingBy { WorldLessons.room(it) }.eachCount() == mapOf("Madrugada" to 7,"Manhã" to 6,"Tarde" to 6,"Noite" to 5)); check(runCatching { WorldLessons.room(24) }.isFailure) }
    @Test fun memoryAids() { check(WorldLessons.aids.size==10 && WorldLessons.aids.map { it.term }.distinct().size==10); check(WorldLessons.aid(" THROUGH ")?.term=="through"); check(WorldLessons.aid("unlisted")==null) }
    @Test fun clozeOnlyWhenSafe() { check(WidgetQuestionPolicy.context("CONTEXTO","quiet","A quiet room.",false,false)=="A _____ room."); check(WidgetQuestionPolicy.context("CONTEXTO","quiet","A quiet room.",true,false)==null); check(WidgetQuestionPolicy.context("CONTEXTO","quiet","A quiet room.",false,true)==null);check(WidgetQuestionPolicy.context("CONTEXTO","go","She goes.",false,false)==null);check(WidgetQuestionPolicy.context("SIGNIFICADO","quiet","A quiet room.",false,false)==null) }
}
