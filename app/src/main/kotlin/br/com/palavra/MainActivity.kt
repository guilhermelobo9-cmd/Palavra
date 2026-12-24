package br.com.palavra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.repository.StatisticsRepository
import br.com.palavra.ui.statistics.StatisticsScreen
import br.com.palavra.ui.onboarding.Step
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import br.com.palavra.ui.onboarding.OnboardingViewModel
import br.com.palavra.ui.onboarding.PalavraTheme
import br.com.palavra.ui.onboarding.OnboardingScreen
import br.com.palavra.widget.WidgetRefresh
import br.com.palavra.ui.importdeck.ImportViewModel
import br.com.palavra.ui.importdeck.ImportScreen

class MainActivity : ComponentActivity() {
    private var onboardingModel: OnboardingViewModel? = null
    private var keyguardConnected by mutableStateOf(false)
    override fun onResume() {
        super.onResume()
        keyguardConnected = WidgetRefresh.keyguardInstalled(applicationContext)
        onboardingModel?.let { if (it.state.value.step == Step.READY) it.refreshDecks() }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val model = ViewModelProvider(this)[OnboardingViewModel::class.java]
        onboardingModel = model
        val catalogModel = ViewModelProvider(this)[br.com.palavra.ui.billing.CatalogViewModel::class.java]
        val importModel = ViewModelProvider(this)[ImportViewModel::class.java]
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            val importState by importModel.state.collectAsStateWithLifecycle()
            val catalogState by catalogModel.state.collectAsStateWithLifecycle()
            var lobinhoPage by rememberSaveable { mutableStateOf(0) }
            var showCatalog by rememberSaveable { mutableStateOf(false) }
            var showImport by rememberSaveable { mutableStateOf(false) }
            val dark = when (state.draft.theme) { "ESCURO", "FLORESTA", "CHUVA", "MEIANOITE", "OUTONO" -> true; "CLARO", "PERGAMINHO" -> false; else -> isSystemInDarkTheme() }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            var showStatistics by rememberSaveable { mutableStateOf(false) }
            val statistics = remember { StatisticsRepository(PalavraDatabase.get(applicationContext)) }
            PalavraTheme(state.draft.theme) {
                val deckId = state.savedDraft?.deckId
                if (lobinhoPage != 0 && state.step == Step.READY) {
                    when (lobinhoPage) {
                        5 -> br.com.palavra.ui.world.WorldScreen(state.decks, { lobinhoPage = 0 }, { lobinhoPage = 6 }, { lobinhoPage = 7 }, onRestored = { lobinhoPage = 0; model.load() })
                        6, 7 -> br.com.palavra.ui.practice.LobinhoScreen(state.decks, deckId, lobinhoPage == 6) { lobinhoPage = 5 }
                        3 -> br.com.palavra.ui.practice.PersonalWordScreen(state.draft.source, state.draft.target, { lobinhoPage = 0 }, { model.refreshDecks() })
                        4 -> br.com.palavra.ui.practice.StoryScreen { lobinhoPage = 0 }
                        8 -> br.com.palavra.ui.history.RecentExposureScreen { lobinhoPage = 0 }
                        else -> br.com.palavra.ui.practice.LobinhoScreen(state.decks, deckId, lobinhoPage == 2) { lobinhoPage = 0 }
                    }
                } else if (showCatalog) {
                    androidx.compose.runtime.LaunchedEffect(Unit) { catalogModel.load() }
                    br.com.palavra.ui.billing.CatalogScreen(catalogState, catalogModel, onBack = { showCatalog = false; model.refreshDecks() }, onSelected = { id -> showCatalog = false; model.selectAvailableDeck(id) })
                } else if (showImport) {
                    if (!importState.opened) androidx.compose.runtime.LaunchedEffect(Unit) { importModel.start(state.draft.source, state.draft.target) }
                    ImportScreen(importState, importModel, onBack = { showImport = false }, onImported = { id ->
                        model.selectImported(id)
                        showImport = false
                    })
                } else if (showStatistics && state.step == Step.READY && deckId != null) {
                    StatisticsScreen(statistics, deckId,
                        state.decks.firstOrNull { it.id == deckId }?.name ?: "Baralho selecionado") { showStatistics = false }
                } else OnboardingScreen(state, model, keyguardConnected = keyguardConnected,
                    onImport = { importModel.start(state.draft.source, state.draft.target); showImport = true },
                    onStatistics = { showStatistics = true }, onCatalog = { showCatalog = true },
                    onPractice = { lobinhoPage = 1 }, onLibrary = { lobinhoPage = 2 },
                    onPersonalWord = { lobinhoPage = 3 }, onStories = { lobinhoPage = 4 }, onWorld = { lobinhoPage = 5 }, onRecent = { lobinhoPage = 8 })
            }
        }
    }
}
