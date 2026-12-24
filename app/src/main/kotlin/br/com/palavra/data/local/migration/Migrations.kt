package br.com.palavra.data.local.migration
import androidx.room.migration.Migration

object Migrations {
    const val VERSION = 1
    // Primeira versão: nenhum predecessor. Adicionar migrations reais ao elevar VERSION.
    val ALL: Array<Migration> = emptyArray()
}
