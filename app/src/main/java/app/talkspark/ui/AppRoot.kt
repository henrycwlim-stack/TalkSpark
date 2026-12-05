package app.talkspark.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.ui.screens.HistoryScreen
import app.talkspark.ui.screens.InputScreen
import app.talkspark.ui.screens.PeopleScreen
import app.talkspark.ui.screens.ResultsScreen
import app.talkspark.ui.screens.SettingsScreen
import app.talkspark.ui.screens.learn.LearnRoot
import app.talkspark.ui.screens.grow.GrowRoot

enum class Tab(val label: String, val icon: ImageVector, val inNav: Boolean = true) {
    SPARK("Spark", Icons.Filled.AutoAwesome),
    LEARN("Learn", Icons.Filled.School),
    GROW("Grow", Icons.Filled.Psychology),
    PEOPLE("People", Icons.Filled.People),
    SETTINGS("Profile", Icons.Filled.AccountCircle),
    HISTORY("History", Icons.Filled.History, inNav = false)   // opened from the Spark header
}

@Composable
fun AppRoot(vm: MainViewModel, learnVm: LearnViewModel, socialVm: SocialViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.SPARK) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(ui.message, ui.error) {
        val msg = ui.error ?: ui.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Tab.entries.filter { it.inNav }.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t || (t == Tab.SPARK && tab == Tab.HISTORY),
                        onClick = {
                            if (t == Tab.SPARK && tab == Tab.SPARK && ui.showResult) vm.closeResult()
                            tab = t
                        },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) }
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when (tab) {
                Tab.SPARK -> {
                    val result = ui.result
                    if (ui.showResult && result != null) ResultsScreen(vm, result, ui.resultInput, onLearn = { topic ->
                        learnVm.generateCourse(topic, context = "Came up as a current hot topic; the learner wants enough to discuss it in small talk")
                        tab = Tab.LEARN
                    })
                    else InputScreen(vm, onOpenSettings = { tab = Tab.SETTINGS }, onOpenHistory = { tab = Tab.HISTORY })
                }
                Tab.LEARN -> LearnRoot(learnVm)
                Tab.GROW -> GrowRoot(socialVm)
                Tab.PEOPLE -> PeopleScreen(vm, onTalkTo = { tab = Tab.SPARK })
                Tab.HISTORY -> {
                    BackHandler { tab = Tab.SPARK }
                    HistoryScreen(vm, onOpen = { tab = Tab.SPARK })
                }
                Tab.SETTINGS -> SettingsScreen(vm)
            }

            if (ui.loading) LoadingOverlay(ui.progress)
        }
    }
}

@Composable
private fun LoadingOverlay(progress: String) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        Card(Modifier.padding(32.dp)) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text(
                    progress.ifBlank { "Working…" },
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
