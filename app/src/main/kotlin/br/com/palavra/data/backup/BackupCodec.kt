package br.com.palavra.data.backup

import br.com.palavra.data.local.entity.*
import br.com.palavra.data.preferences.Preferencias
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

internal object BackupCodec {
    const val MAX_BYTES = 32 * 1024 * 1024
    private fun JSONObject.long(k: String): Long = when(val v=get(k)) { is Int -> v.toLong(); is Long -> v; else -> error("Número inteiro inválido: $k.") }
    private fun JSONObject.id(k: String): Long = long(k).also { require(it in 1 until Long.MAX_VALUE) { "ID inválido." } }
    private fun JSONObject.int(k: String): Int = long(k).also { require(it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) }.toInt()
    private fun JSONObject.string(k: String): String = (get(k) as? String ?: error("Campo textual inválido: $k.")).also { require(it.length <= 32768) }
    private fun JSONObject.optStringStrict(k: String): String? = if(get(k)==JSONObject.NULL) null else string(k)
    private fun JSONObject.optLongStrict(k: String): Long? = if(get(k)==JSONObject.NULL) null else long(k)
    private fun JSONObject.flag(k: String): Boolean = int(k).let { require(it in 0..1); it==1 }
    private fun JSONObject.bool(k: String): Boolean = get(k) as? Boolean ?: error("Campo booleano inválido: $k.")
    private fun JSONObject.optBoolStrict(k: String, d: Boolean): Boolean = if(has(k)) bool(k) else d
    private fun JSONObject.optTextStrict(k: String, d: String): String = if(has(k)) string(k) else d
    private fun JSONObject.rating(k: String): Avaliacao? = optStringStrict(k)?.let(Avaliacao::valueOf)
    private fun <T> JSONArray.mapRows(max: Int, f:(JSONObject)->T): List<T> { require(length() <= max) { "Arquivo excede o limite de registros." }; return List(length()) { f(getJSONObject(it)) } }
    fun parse(text: String): BackupDocument {
        val root = JSONObject(text)
        require(root.string("format") == "palavra-logical-backup" && root.int("version") == 1 && root.int("databaseSchema") == 1) { "Formato ou versão de backup não suportados." }
        val t = root.getJSONObject("tables"); val p = root.getJSONObject("preferences")
        val decks=t.getJSONArray("Deck").mapRows(20000) { Deck(it.id("id"),it.string("nome"),it.string("idiomaOrigem"),it.string("idiomaDestino"),it.flag("isPremium"),it.flag("isImportado")) }
        val words=t.getJSONArray("Word").mapRows(200000) { r -> val tags=JSONArray(r.string("tags")); require(tags.length()<=500); Word(r.id("id"),r.id("deckId"),r.string("termo"),r.string("traducao"),r.optStringStrict("exemplo"),r.optStringStrict("classeGramatical"),List(tags.length()){ i -> tags.get(i) as? String ?: error("Tag inválida.") }) }
        val states=t.getJSONArray("ReviewState").mapRows(200000) { ReviewState(it.id("wordId"),it.int("intervaloDias"),(it.get("fatorFacilidade") as? Number ?: error("Fator inválido.")).toDouble(),it.long("proximaRevisao"),it.rating("ultimaAvaliacao"),it.int("contadorAcertos"),it.int("contadorErros"),it.flag("isDificil")) }
        val sessions=t.getJSONArray("Session").mapRows(300000) { Session(it.id("id"),it.long("iniciadaEm"),it.int("cartoesRespondidos"),it.int("acertos"),it.id("deckId"),it.string("cicloId"),it.optLongStrict("encerradaEm")) }
        val cards=t.getJSONArray("SessionCard").mapRows(600000) { SessionCard(it.id("id"),it.id("sessionId"),it.id("wordId"),it.int("posicao"),it.optLongStrict("reveladoEm"),it.optLongStrict("respondidoEm"),it.rating("avaliacao"),EstadoCartao.valueOf(it.string("estado"))) }
        val deckIds = if (p.has("deckIds")) { val a=p.getJSONArray("deckIds"); require(a.length()<=40); List(a.length()){ i -> when(val v=a.get(i)){ is Int -> v.toLong(); is Long -> v; else -> error("Baralho inválido.") } } } else emptyList()
        val prefs=Preferencias(p.string("idiomaOrigem"),p.string("idiomaDestino"),p.optLongStrict("deckId"),p.int("inicioMinutos"),p.int("fimMinutos"),p.int("frequenciaMinutos"),p.int("limiteDiario"),p.bool("audioAutomatico"),p.string("tema"),p.optTextStrict("widgetPalette","PADRAO"),p.optBoolStrict("widgetMascot",true),p.optBoolStrict("notificationsPaused",false),p.optTextStrict("widgetQuestion","SIGNIFICADO"),p.optBoolStrict("exposureMode",true),deckIds)
        val a=root.getJSONArray("favorites");require(a.length()<=10000);val favorites=List(a.length()){i->when(val v=a.get(i)){is Int->v.toLong();is Long->v;else->error("Favorito inválido.")}};require(favorites.size==favorites.toSet().size)
        return BackupDocument(decks,words,states,sessions,cards,prefs,favorites.toSet()).also { it.validate() }
    }
}
