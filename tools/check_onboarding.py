"""Runs actual pure Kotlin parser/model on desktop; only DTOs are isolated from Android files.
Requires Python 3, JDK and kotlinc. Does not compile Android, Compose or Room."""
from pathlib import Path
import subprocess, tempfile
root=Path(__file__).resolve().parents[1]
base=root/'app/src/main/kotlin/br/com/palavra'
with tempfile.TemporaryDirectory() as tmp:
    tmp=Path(tmp)
    prefs=(base/'data/preferences/PreferencesRepository.kt').read_text().split('data class Preferencias(',1)[1].split('\nclass PreferencesRepository',1)[0]
    (tmp/'Prefs.kt').write_text('package br.com.palavra.data.preferences\nimport java.util.Locale\ndata class Preferencias('+prefs)
    word=(base/'data/repository/PalavraRepository.kt').read_text().split('data class NewWord(',1)[1].split('/** Contrato',1)[0]
    (tmp/'Word.kt').write_text('package br.com.palavra.data.repository\ndata class NewWord('+word)
    deck=(base/'data/local/entity/Entities.kt').read_text().split('data class Deck(',1)[1].split('\n@Entity',1)[0].replace('@PrimaryKey(autoGenerate = true) ','')
    (tmp/'Deck.kt').write_text('package br.com.palavra.data.local.entity\ndata class Deck('+deck)
    (tmp/'Main.kt').write_text('''import br.com.palavra.data.content.BundledDeckParser
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.ui.onboarding.*
import java.io.File
fun main(args: Array<String>) {
    val text = File(args[0]).readText()
    val words = BundledDeckParser.parse(text)
    check(words.size == 120 && words.map { it.termo }.toSet().size == 120)
    check(words.all { !it.exemplo.isNullOrBlank() && !it.classeGramatical.isNullOrBlank() && it.tags.isNotEmpty() })
    check(runCatching { BundledDeckParser.parse(text.replaceFirst("achieve\\t", "acquire\\t")) }.isFailure)
    check(runCatching { BundledDeckParser.parse(text.substringBeforeLast("throughout\\t")) }.isFailure)
    check(runCatching { BundledDeckParser.parse(text.replaceFirst("alcançar; realizar", "")) }.isFailure)
    println("PASS: 120 unique complete records; duplicate, missing and incomplete rows rejected")
    check(parseMinutes("23:59") == 1439 && parseMinutes("24:00") == null && parseMinutes("8:00") == null)
    check(Draft(start="22:00",end="08:00").routineError() == null)
    check(Draft(start="08:00",end="08:00").routineError() != null)
    check(Draft(frequency="14").routineError() != null && Draft(limit="0").routineError() != null)
    println("PASS: time limits, overnight window, frequency and daily cap")
    val decks = listOf(DeckOption(1,"English","pt-BR","en-US",120), DeckOption(2,"Empty","pt-BR","es-ES",0))
    check(matchingDecks(decks,"pt-BR","en-US").map { it.id } == listOf(1L))
    check(matchingDecks(decks,"pt-BR","es-ES").isEmpty())
    check(matchingDecks(decks,"en-US","pt-BR").isEmpty())
    val p = Draft(deckId=1,frequency="60").applyTo(Preferencias(audioAutomatico=true))
    check(p.audioAutomatico && p.frequenciaMinutos==60 && p.deckId==1L)
    check(Draft.from(p).applyTo(p)==p)
    val customized = p.copy(widgetPalette="MEIANOITE", widgetMascot=false, notificationsPaused=true)
    check(Draft.from(customized).applyTo(customized)==customized)
    check(runCatching { customized.copy(widgetPalette="invalid").validate() }.isFailure)
    val native = Draft(source="pt-BR",target="pt-BR",deckId=1).applyTo(p)
    check(native.idiomaOrigem=="pt-BR" && native.idiomaDestino=="pt-BR" && native.activeDeckIds()==listOf(1L))
    println("PASS: exact pair filtering, preserving unrelated settings, preference round trip, native pt-BR pair")
}''')
    jar=tmp/'checks.jar'
    subprocess.run(['kotlinc',str(base/'data/content/BundledDeckParser.kt'),str(base/'ui/onboarding/OnboardingModel.kt'),str(base/'domain/schedule/DeckSelection.kt'),*map(str,tmp.glob('*.kt')),'-include-runtime','-d',str(jar)],check=True)
    subprocess.run(['java','-jar',str(jar),str(root/'app/src/main/assets/decks/en-us-exams-v1.tsv')],check=True)
