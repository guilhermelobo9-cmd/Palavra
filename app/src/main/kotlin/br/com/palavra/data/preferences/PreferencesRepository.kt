package br.com.palavra.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import java.util.Locale

private val Context.palavraDataStore by preferencesDataStore(name = "palavra_preferences")

data class Preferencias(
    val idiomaOrigem: String = "pt-BR", val idiomaDestino: String = "en-US",
    val deckId: Long? = null, val inicioMinutos: Int = 480, val fimMinutos: Int = 1320,
    val frequenciaMinutos: Int = 120, val limiteDiario: Int = 12,
    val audioAutomatico: Boolean = false, val tema: String = "SISTEMA",
    val widgetPalette: String = "PADRAO", val widgetMascot: Boolean = true, val notificationsPaused: Boolean = false, val widgetQuestion: String = "SIGNIFICADO", val exposureMode: Boolean = true,
    val deckIds: List<Long> = emptyList()
) {
    fun activeDeckIds(): List<Long> = br.com.palavra.domain.schedule.DeckSelection.active(deckId, deckIds)
    fun validate() {
        require(idiomaOrigem.isNotBlank() && idiomaDestino.isNotBlank())
        val orig = Locale.Builder().setLanguageTag(idiomaOrigem).build()
        val dest = Locale.Builder().setLanguageTag(idiomaDestino).build()
        require(orig.language.isNotBlank() && dest.language.isNotBlank())
        require(deckId == null || deckId > 0)
        require(deckIds.size <= br.com.palavra.domain.schedule.DeckSelection.MAX && deckIds.all { it > 0 } && deckIds.size == deckIds.toSet().size)
        require(inicioMinutos in 0..1439 && fimMinutos in 0..1439 && inicioMinutos != fimMinutos)
        require(frequenciaMinutos in 15..1440 && limiteDiario > 0)
        require(tema in setOf("SISTEMA", "CLARO", "ESCURO", "FLORESTA", "PERGAMINHO", "CHUVA", "MEIANOITE", "OUTONO"))
        require(widgetQuestion in setOf("SIGNIFICADO", "CONTEXTO"))
        require(widgetPalette in setOf("PADRAO", "FLORESTA", "PERGAMINHO", "MEIANOITE", "MINIMALISTA"))
    }
}

class PreferencesRepository(context: Context) {
    private val store = context.applicationContext.palavraDataStore
    private object K {
        val origem = stringPreferencesKey("idioma_origem")
        val destino = stringPreferencesKey("idioma_destino")
        val deck = longPreferencesKey("deck_id")
        val inicio = intPreferencesKey("inicio_minutos")
        val fim = intPreferencesKey("fim_minutos")
        val freq = intPreferencesKey("frequencia_minutos")
        val limite = intPreferencesKey("limite_diario")
        val audio = booleanPreferencesKey("audio_automatico")
        val tema = stringPreferencesKey("tema")
        val palette = stringPreferencesKey("widget_palette")
        val mascot = booleanPreferencesKey("widget_mascot")
        val paused = booleanPreferencesKey("notifications_paused")
        val question = stringPreferencesKey("widget_question")
        val favorites = stringSetPreferencesKey("favorite_word_ids")
        val exposure = booleanPreferencesKey("exposure_mode")
        val exposureDay = stringPreferencesKey("exposure_delivery_day")
        val exposureSlots = stringSetPreferencesKey("exposure_delivery_slots")
        val decks = stringPreferencesKey("deck_ids")
        val skipSlot = stringPreferencesKey("exposure_skip_slot")
        val skipOffset = intPreferencesKey("exposure_skip_offset")
        val history = stringPreferencesKey("exposure_history")
        val lastSeen = longPreferencesKey("exposure_last_word")
    }
    private fun decode(p: Preferences): Preferencias = Preferencias(
        p[K.origem] ?: "pt-BR", p[K.destino] ?: "en-US", p[K.deck],
        p[K.inicio] ?: 480, p[K.fim] ?: 1320, p[K.freq] ?: 120,
        p[K.limite] ?: 12, p[K.audio] ?: false, p[K.tema] ?: "SISTEMA", p[K.palette] ?: "PADRAO", p[K.mascot] ?: true, p[K.paused] ?: false, p[K.question] ?: "SIGNIFICADO", p[K.exposure] ?: true,
        br.com.palavra.domain.schedule.DeckSelection.decode(p[K.decks]))
    val values: Flow<Preferencias> = store.data.map(::decode)
    val favorites: Flow<Set<Long>> = store.data.map { p -> p[K.favorites].orEmpty().mapNotNull { it.toLongOrNull()?.takeIf { id -> id > 0 } }.toSet() }
    suspend fun backupSnapshot(): Pair<Preferencias, Set<Long>> {
        val p=store.data.first()
        return decode(p) to p[K.favorites].orEmpty().mapNotNull { it.toLongOrNull()?.takeIf { id -> id > 0 } }.toSet()
    }
    suspend fun toggleFavorite(wordId: Long) {
        require(wordId > 0)
        store.edit { p ->
            val current = p[K.favorites].orEmpty()
            val key = wordId.toString()
            if (key in current) p[K.favorites] = current - key
            else { require(current.size < 10000) { "Limite de favoritos atingido." }; p[K.favorites] = current + key }
        }
    }
    /** Restore settings and favorites in one DataStore transaction. */
    suspend fun replaceFromBackup(v: Preferencias, favorites: Set<Long>) {
        v.validate(); require(favorites.size <= 10000 && favorites.all { it > 0 })
        store.edit { p -> write(p,v); p[K.favorites] = favorites.map(Long::toString).toSet() }
    }
    private fun write(p: MutablePreferences, v: Preferencias) {
        p[K.origem] = v.idiomaOrigem; p[K.destino] = v.idiomaDestino
        if (v.deckId == null) p.remove(K.deck) else p[K.deck] = v.deckId
        p[K.inicio] = v.inicioMinutos; p[K.fim] = v.fimMinutos
        p[K.freq] = v.frequenciaMinutos; p[K.limite] = v.limiteDiario
        p[K.audio] = v.audioAutomatico; p[K.tema] = v.tema
        p[K.palette] = v.widgetPalette; p[K.mascot] = v.widgetMascot; p[K.paused] = v.notificationsPaused; p[K.question] = v.widgetQuestion; p[K.exposure] = v.exposureMode
        val ids = v.activeDeckIds()
        if (ids.isEmpty()) p.remove(K.decks) else p[K.decks] = br.com.palavra.domain.schedule.DeckSelection.encode(ids)
    }
    suspend fun exposureSkip(slotId: String): Int {
        val p = store.data.first()
        return br.com.palavra.domain.schedule.ExposureRotation.offsetForSlot(p[K.skipSlot], slotId, p[K.skipOffset] ?: 0)
    }
    suspend fun advanceExposure(slotId: String) {
        store.edit { p ->
            val current = br.com.palavra.domain.schedule.ExposureRotation.offsetForSlot(p[K.skipSlot], slotId, p[K.skipOffset] ?: 0)
            p[K.skipSlot] = slotId
            p[K.skipOffset] = br.com.palavra.domain.schedule.ExposureRotation.nextOffset(current)
        }
    }
    suspend fun recentHistory(): List<br.com.palavra.domain.schedule.RecentExposure> =
        br.com.palavra.domain.schedule.ExposureHistory.decode(store.data.first()[K.history])
    suspend fun recordExposure(wordId: Long, seenAt: Long) {
        store.edit { p ->
            if (p[K.lastSeen] == wordId) return@edit
            val next = br.com.palavra.domain.schedule.ExposureHistory.record(
                br.com.palavra.domain.schedule.ExposureHistory.decode(p[K.history]), wordId, seenAt)
            p[K.history] = br.com.palavra.domain.schedule.ExposureHistory.encode(next)
            p[K.lastSeen] = wordId
        }
    }
    /** Delivery ledger only: a reading never creates a review or marks a word learned. */
    suspend fun reserveExposure(day: String, slot: String, limit: Int): Boolean {
        var accepted = false
        store.edit { p ->
            val slots = if (p[K.exposureDay] == day) p[K.exposureSlots].orEmpty() else emptySet()
            if (slot !in slots && slots.size < limit) {
                p[K.exposureDay] = day; p[K.exposureSlots] = slots + slot; accepted = true
            }
        }
        return accepted
    }
    suspend fun update(transform: (Preferencias) -> Preferencias) {
        store.edit { p -> val v = transform(decode(p)); v.validate(); write(p,v) }
    }
}
