package br.com.palavra.data.local
import androidx.room.TypeConverter
import br.com.palavra.data.local.entity.*
import org.json.JSONArray

class Converters {
    @TypeConverter fun tagsToJson(tags: List<String>): String = JSONArray(tags).toString()
    @TypeConverter fun jsonToTags(json: String): List<String> = JSONArray(json).let { a -> List(a.length()) { a.getString(it) } }
    @TypeConverter fun ratingToString(value: Avaliacao?): String? = value?.name
    @TypeConverter fun stringToRating(value: String?): Avaliacao? = value?.let(Avaliacao::valueOf)
    @TypeConverter fun stateToString(value: EstadoCartao): String = value.name
    @TypeConverter fun stringToState(value: String): EstadoCartao = EstadoCartao.valueOf(value)
}
