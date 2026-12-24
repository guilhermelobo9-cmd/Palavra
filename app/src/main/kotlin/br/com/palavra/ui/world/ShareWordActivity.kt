package br.com.palavra.ui.world

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.ui.onboarding.PalavraTheme
import br.com.palavra.ui.practice.PersonalWordScreen
import kotlinx.coroutines.flow.first

class ShareWordActivity: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (br.com.palavra.data.backup.LocalBackup.pending(applicationContext)) { finish(); return }
        val shared = runCatching { if(intent.action==Intent.ACTION_SEND && intent.type=="text/plain") intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim() else null }.getOrNull()
        if(shared.isNullOrBlank() || shared.length>200 || shared.any { it=='\n' || it=='\r' }) {
            setContent { PalavraTheme("SISTEMA") { Column(Modifier.safeDrawingPadding().padding(24.dp)) { Text("Compartilhe uma palavra ou frase curta de até 200 caracteres."); Button(onClick={finish()}){Text("Fechar")} } } }; return
        }
        val prefs=PreferencesRepository(applicationContext)
        setContent {
            var source by remember { mutableStateOf("pt-BR") };var target by remember { mutableStateOf("en-US") };var ready by remember { mutableStateOf(false) };var theme by remember { mutableStateOf("SISTEMA") }
            var confirmed by remember { mutableStateOf(false) }
            LaunchedEffect(Unit){val p=prefs.values.first();source=p.idiomaOrigem;target=p.idiomaDestino;theme=p.tema;ready=true}
            PalavraTheme(theme){
                if(confirmed) PersonalWordScreen(source,target,{finish()},{},initialTerm=shared)
                else Surface(Modifier.fillMaxSize()){Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                    Text("Guardar palavra compartilhada",style=MaterialTheme.typography.headlineSmall)
                    Text(shared);Text(if (source == target) "Confirme o idioma e depois informe o significado. Nada é salvo automaticamente." else "Confirme o par de idiomas e depois informe a tradução. Nada é salvo automaticamente.")
                    OutlinedTextField(source,{source=it},label={Text("Seu idioma (ex.: pt-BR)")},singleLine=true)
                    OutlinedTextField(target,{target=it},label={Text("Idioma estudado (ex.: pt-BR ou en-US)")},singleLine=true)
                    val valid=br.com.palavra.domain.language.LanguagePair.valid(source)&&br.com.palavra.domain.language.LanguagePair.valid(target)
                    Button(enabled=ready&&valid,onClick={source=java.util.Locale.forLanguageTag(source).toLanguageTag();target=java.util.Locale.forLanguageTag(target).toLanguageTag();confirmed=true}){Text("Continuar")}
                    TextButton(onClick={finish()}){Text("Cancelar")}
                }}
            }
        }
    }
}
