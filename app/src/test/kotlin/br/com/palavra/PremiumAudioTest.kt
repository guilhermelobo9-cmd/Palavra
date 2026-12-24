package br.com.palavra

import br.com.palavra.domain.billing.PremiumCatalog
import br.com.palavra.domain.audio.*
import org.junit.Test
import java.util.Locale

class PremiumAudioTest {
    private val p = PremiumCatalog.products.first()
    private fun voice(name: String, tag: String, network: Boolean = false, installed: Boolean = true, quality: Int = 100) =
        VoiceCandidate(name, Locale.forLanguageTag(tag), network, installed, quality)
    @Test fun uniqueCatalogIdentities() {
        val all = PremiumCatalog.products
        check(all.size == 2 && all.distinctBy { it.sku }.size == all.size)
        check(all.distinctBy { Triple(it.name,it.source,it.target) }.size == all.size)
        check(PremiumCatalog.product("unknown") == null)
    }
    @Test fun entitlementRequiresExactIdentity() {
        fun matches(name: String = p.name, source: String = p.source, target: String = p.target, premium: Boolean = true, imported: Boolean = false) =
            PremiumCatalog.matches(p, name, source, target, premium, imported)
        check(matches()); check(!matches(premium = false)); check(!matches(imported = true))
        check(!matches(name = "Fake")); check(!matches(target = "es-ES")); check(!matches(source = "fr-FR"))
    }
    @Test fun parserRejectsPartialAndDuplicateDecks() {
        val header = "termo\ttraducao\texemplo\tclasse\n"
        val mini = p.copy(count = 2)
        val a = "a\tuma\tExample A\tsubstantivo\n"
        val b = "b\tduas\tExample B\tsubstantivo\n"
        check(PremiumCatalog.parse(mini, header+a+b).size == 2)
        check(runCatching { PremiumCatalog.parse(mini, header+a) }.isFailure)
        check(runCatching { PremiumCatalog.parse(mini, header+a+a) }.isFailure)
        check(runCatching { PremiumCatalog.parse(mini, header+a+"b\t\tExample B\tverb") }.isFailure)
    }
    @Test fun networkAndMissingVoiceRejected() {
        check(OfflineVoicePolicy.choose("en-US", listOf(voice("online", "en-US", network = true), voice("missing", "en-US", installed = false))) == null)
    }
    @Test fun exactLocalePreferredOverHigherQualityOtherLocale() {
        check(OfflineVoicePolicy.choose("en-US", listOf(voice("GB", "en-GB",quality=500), voice("US", "en-US")))?.name == "US")
    }
    @Test fun sameLanguageOfflineFallbackOnly() {
        check(OfflineVoicePolicy.choose("es-ES", listOf(voice("en", "en-US"),voice("mx","es-MX")))?.name == "mx")
        check(OfflineVoicePolicy.choose("ja-JP", listOf(voice("en", "en-US"))) == null)
    }
    @Test fun qualityAndStableTieBreak() {
        check(OfflineVoicePolicy.choose("en-US", listOf(voice("c","en-US",quality=300),voice("b","en-US",quality=300),voice("a","en-US",quality=100)))?.name == "b")
    }
    @Test fun explicitScriptCannotSilentlyChange() {
        check(OfflineVoicePolicy.choose("zh-Hant-TW", listOf(voice("simplified","zh-Hans-CN"),voice("traditional","zh-Hant-HK")))?.name == "traditional")
        check(OfflineVoicePolicy.choose("und", listOf(voice("en","en-US"))) == null)
    }
}
