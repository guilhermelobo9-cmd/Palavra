package br.com.palavra.data.backup

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.util.AtomicFile
import androidx.room.withTransaction
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.EstadoCartao
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.data.content.*
import br.com.palavra.domain.billing.PremiumCatalog
import br.com.palavra.data.repository.NewWord
import br.com.palavra.notification.ReviewNotifications
import br.com.palavra.widget.ReviewGate
import br.com.palavra.widget.WidgetRefresh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Logical v1 backups; the old snapshot is durable before any mutation. */
internal object LocalBackup {
    private val tables = listOf("Deck", "Word", "ReviewState", "Session", "SessionCard")
    private fun safety(context: Context) = File(context.filesDir,"palavra-pre-restore.json")
    private fun journal(context: Context) = File(context.filesDir,"palavra-restore-pending")
    fun pending(context: Context) = journal(context).exists()
    fun hasSafety(context: Context) = safety(context).exists()
    private fun readBounded(input: InputStream): ByteArray = input.use { stream ->
        val out=ByteArrayOutputStream(); val buffer=ByteArray(16384)
        while(true){val n=stream.read(buffer);if(n<0)break;if(n==0)continue
            require(out.size()+n<=BackupCodec.MAX_BYTES){"Arquivo maior que 32 MiB."};out.write(buffer,0,n)}
        out.toByteArray()
    }
    private fun decode(bytes: ByteArray) = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
    private fun atomicWrite(file: File, bytes: ByteArray) {
        val a=AtomicFile(file);val stream=a.startWrite()
        try { stream.write(bytes);a.finishWrite(stream) } catch(t: Throwable){a.failWrite(stream);throw t}
        check(a.openRead().use { it.readBytes().contentEquals(bytes) }) { "Não foi possível confirmar a gravação de segurança." }
    }
    private suspend fun snapshot(db: PalavraDatabase, pref: PreferencesRepository): ByteArray {
        val (p,favorites) = pref.backupSnapshot()
        val data = db.withTransaction {
            JSONObject().also { obj -> tables.forEach { table ->
                val rows = JSONArray()
                db.openHelper.readableDatabase.query("SELECT * FROM `$table`").use { cursor ->
                    while (cursor.moveToNext()) {
                        val row = JSONObject()
                        for (i in 0 until cursor.columnCount) {
                            val value: Any = when (cursor.getType(i)) {
                                Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                                Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i)
                                Cursor.FIELD_TYPE_STRING -> cursor.getString(i)
                                else -> error("Tipo inesperado no banco.")
                            }
                            row.put(cursor.getColumnName(i), value)
                        }
                        rows.put(row)
                    }
                };obj.put(table, rows)
            } }
        }
        val bytes=JSONObject().put("format", "palavra-logical-backup").put("version", 1).put("databaseSchema", 1)
            .put("createdAt", System.currentTimeMillis()).put("tables", data)
            .put("preferences", JSONObject().put("idiomaOrigem",p.idiomaOrigem).put("idiomaDestino",p.idiomaDestino)
                .put("deckId",p.deckId ?: JSONObject.NULL).put("inicioMinutos",p.inicioMinutos).put("fimMinutos",p.fimMinutos)
                .put("frequenciaMinutos",p.frequenciaMinutos).put("limiteDiario",p.limiteDiario).put("audioAutomatico",p.audioAutomatico)
                .put("tema",p.tema).put("widgetPalette",p.widgetPalette).put("widgetMascot",p.widgetMascot).put("notificationsPaused",p.notificationsPaused).put("widgetQuestion",p.widgetQuestion).put("exposureMode",p.exposureMode).put("deckIds", JSONArray(p.activeDeckIds())))
            .put("favorites",JSONArray(favorites.sorted())).toString().toByteArray(Charsets.UTF_8)
        require(bytes.size<=BackupCodec.MAX_BYTES){"Dados excedem o limite de 32 MiB do backup."}
        return bytes
    }
    private fun writeDocument(context: Context, uri: Uri, bytes: ByteArray) {
        require(uri.scheme=="content")
        requireNotNull(context.contentResolver.openOutputStream(uri,"wt")){"Não foi possível abrir o arquivo."}.use{it.write(bytes);it.flush()}
    }
    suspend fun export(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val bytes=ReviewGate.mutex.withLock { check(!pending(context)){"Há uma recuperação pendente."};snapshot(PalavraDatabase.get(context),PreferencesRepository(context)) }
        writeDocument(context,uri,bytes)
    }
    suspend fun exportSafety(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val bytes=ReviewGate.mutex.withLock { readBounded(AtomicFile(safety(context)).openRead()) };writeDocument(context,uri,bytes)
    }
    /** Ensure restored public/premium decks really match the local shipped content. */
    private fun validateCatalog(context: Context, doc: BackupDocument) {
        val groups=doc.words.groupBy{it.deckId}
        val identities=mutableSetOf<Triple<String,String,String>>()
        doc.decks.filter{!it.isImportado}.forEach { d ->
            require(identities.add(Triple(d.nome,d.idiomaOrigem,d.idiomaDestino))){"Baralho embarcado duplicado."}
            val expected: List<NewWord> = if(d.isPremium) {
                val p=PremiumCatalog.products.singleOrNull{PremiumCatalog.matches(it,d.nome,d.idiomaOrigem,d.idiomaDestino,d.isPremium,d.isImportado)} ?: error("Baralho premium desconhecido.")
                PremiumCatalog.parse(p,context.assets.open(p.asset).bufferedReader(Charsets.UTF_8).use{it.readText()}).map{NewWord(it.term,it.translation,it.example,it.grammar,listOf("premium",p.sku))}
            } else {
                val f=FreeStudyCatalog.all.firstOrNull{it.name==d.nome && d.idiomaOrigem==FreeStudyCatalog.SOURCE && d.idiomaDestino==FreeStudyCatalog.TARGET}
                val w=WorldCatalog.all.firstOrNull{it.name==d.nome && d.idiomaOrigem==WorldCatalog.SOURCE && d.idiomaDestino==it.target}
                val n=PortugueseCatalog.all.firstOrNull{it.name==d.nome && d.idiomaOrigem==PortugueseCatalog.SOURCE && d.idiomaDestino==PortugueseCatalog.TARGET}
                val asset=f?.asset?:w?.asset?:n?.asset?:error("Baralho embarcado desconhecido.")
                BundledDeckParser.parse(context.assets.open(asset).bufferedReader(Charsets.UTF_8).use{it.readText()},f?.count?:w?.count?:checkNotNull(n).count)
            }
            val actual=groups[d.id].orEmpty().map{NewWord(it.termo,it.traducao,it.exemplo,it.classeGramatical,it.tags)}
            require(actual.size==expected.size && actual.toSet()==expected.toSet()){ "Conteúdo de um baralho embarcado não corresponde ao original." }
        }
    }
    suspend fun prepare(context: Context, uri: Uri): BackupDocument = withContext(Dispatchers.IO) {
        require(uri.scheme=="content")
        val bytes=readBounded(requireNotNull(context.contentResolver.openInputStream(uri)){"Não foi possível abrir o arquivo."})
        BackupCodec.parse(decode(bytes)).also { validateCatalog(context,it) }
    }
    /** Must run inside Room transaction. Only fixed table names; DAO inserts use bound parameters. */
    internal suspend fun writeRows(db: PalavraDatabase, doc: BackupDocument, expireOpen: Boolean) {
        val sql=db.openHelper.writableDatabase
        tables.asReversed().forEach{sql.execSQL("DELETE FROM `$it`")}
        doc.decks.forEach{db.decks().insert(it)}
        doc.words.chunked(500).forEach{db.words().insertAll(it)}
        doc.states.chunked(500).forEach{db.reviews().insertAll(it)}
        doc.sessions.forEach{db.sessions().insert(it)}
        doc.cards.chunked(500).forEach{db.cards().insertAll(it)}
        if(expireOpen) doc.sessions.filter{it.encerradaEm==null}.forEach { s ->
            db.cards().finishPending(s.id,EstadoCartao.EXPIRADO)
            val lastActivity = doc.cards.asSequence().filter { it.sessionId == s.id }
                .flatMap { sequenceOf(it.reveladoEm,it.respondidoEm) }.filterNotNull().maxOrNull() ?: s.iniciadaEm
            db.sessions().close(s.id,maxOf(System.currentTimeMillis(),s.iniciadaEm,lastActivity))
        }
        sql.query("PRAGMA foreign_key_check").use{check(!it.moveToFirst()){ "Integridade referencial inválida." }}
    }
    private suspend fun apply(context: Context, doc: BackupDocument, expireOpen: Boolean) {
        val db=PalavraDatabase.get(context);val prefs=PreferencesRepository(context)
        db.withTransaction {
            writeRows(db,doc,expireOpen)
            // Separate stores cannot commit atomically; the durable journal enables rollback on restart.
            prefs.replaceFromBackup(doc.preferences,doc.favorites)
        }
    }
    private suspend fun recoverLocked(context: Context) {
        if(!pending(context))return
        val old=BackupCodec.parse(decode(readBounded(AtomicFile(safety(context)).openRead())))
        apply(context,old,false)
        check(journal(context).delete()){ "Não foi possível finalizar a recuperação." }
    }
    suspend fun recoverInterrupted(context: Context) = withContext(NonCancellable+Dispatchers.IO) {
        ReviewGate.mutex.withLock { recoverLocked(context) }
    }
    suspend fun restore(context: Context, doc: BackupDocument) = withContext(NonCancellable+Dispatchers.IO) {
        ReviewGate.mutex.withLock {
            check(!pending(context)){"Abra o aplicativo novamente para concluir a recuperação anterior."}
            doc.validate();validateCatalog(context,doc)
            val old=snapshot(PalavraDatabase.get(context),PreferencesRepository(context))
            BackupCodec.parse(decode(old)) // verify the rescue file is usable before writing anything
            atomicWrite(safety(context),old)
            atomicWrite(journal(context),byteArrayOf(1))
            try {
                ReviewNotifications(context).cancelOthers()
                apply(context,doc,true)
                check(journal(context).delete()){ "Não foi possível finalizar a restauração." }
            } catch(t: Throwable) {
                // Never clear marker if compensation fails; main startup retries recovery.
                try { recoverLocked(context) } catch(recovery: Throwable) { t.addSuppressed(recovery) }
                throw t
            }
        }
        runCatching { WidgetRefresh.all(context) } // The restore is committed; refresh is best-effort.
    }
}
